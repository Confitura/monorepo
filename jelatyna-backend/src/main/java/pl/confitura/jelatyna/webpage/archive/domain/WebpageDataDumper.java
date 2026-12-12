package pl.confitura.jelatyna.webpage.archive.domain;

import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;
import pl.confitura.jelatyna.conference.agenda.domain.*;
import pl.confitura.jelatyna.conference.edition.domain.EditionMadeCurrent;
import pl.confitura.jelatyna.conference.presentation.domain.PublicSpeaker;
import pl.confitura.jelatyna.conference.edition.domain.Edition;
import pl.confitura.jelatyna.conference.edition.domain.EditionRepository;
import pl.confitura.jelatyna.webpage.faq.domain.FaqEntryDto;
import pl.confitura.jelatyna.webpage.faq.domain.FaqEntryRepository;
import pl.confitura.jelatyna.webpage.news.domain.NewsEntryRepository;
import pl.confitura.jelatyna.webpage.partner.domain.PartnerDto;
import pl.confitura.jelatyna.webpage.partner.domain.PartnerRepository;
import pl.confitura.jelatyna.webpage.page.domain.Page;
import pl.confitura.jelatyna.webpage.page.domain.PageRepository;
import pl.confitura.jelatyna.conference.presentation.domain.Presentation;
import pl.confitura.jelatyna.conference.presentation.domain.PresentationRepository;
import pl.confitura.jelatyna.identity.user.domain.PublicProfile;
import pl.confitura.jelatyna.identity.user.domain.UserRepository;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toSet;

@RequiredArgsConstructor
@Slf4j
public class WebpageDataDumper {

    private final ObjectMapper objectMapper;
    private final String resourcesFolder;
    private final EditionRepository editionRepository;

    private final UserRepository userRepository;
    private final PageRepository pageRepository;
    private final NewsEntryRepository newsEntryRepository;
    private final PresentationRepository presentationRepository;

    // Agenda-related repositories
    private final AgendaService agendaService;
    private final DayRepository dayRepository;
    private final TimeSlotsRepository timeSlotsRepository;
    private final RoomRepository roomRepository;
    private final FaqEntryRepository faqEntryRepository;
    private final PartnerRepository partnerRepository;

    private final AtomicReference<Instant> lastDumpAt = new AtomicReference<>();

    // Synchronized, so one run's cleanup never removes a file an overlapping run just wrote.
    @Scheduled(fixedRate = 600000)
    @Transactional
    public synchronized void dumpAll() {
        Edition edition = editionRepository.findCurrent();
        DumpFolder folder = new DumpFolder(Path.of(resourcesFolder, "edition-" + edition.getYear()));
        dumpEdition(edition, folder);
        dumpAdmins(folder);
        dumpVolunteers(folder);
        dumpSpeakers(edition, folder);
        dumpAcceptedPresentations(edition, folder);
        dumpAcceptedWorkshops(edition, folder);
        dumpPages(folder);
        dumpNews(folder);
        dumpAgendaByDay(edition, folder);
        dumpFaqEntries(folder);
        dumpPartners(folder);
        // Only once every write succeeded: a failed run leaves the published files as they were.
        folder.removeUnwritten("users", "pages", "agenda");
        lastDumpAt.set(Instant.now());
    }

    // Runs once the switch commits, so it dumps into the new Edition's folder, in a transaction of its own.
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void dumpForTheNewCurrentEdition(EditionMadeCurrent event) {
        // The switch stands even if this dump fails: the scheduled dump retries within ten minutes.
        try {
            dumpAll();
        } catch (Exception e) {
            log.error("Dumping Edition {} after it became current failed", event.current().getId(), e);
        }
    }

    public Instant getLastDumpAt() {
        return lastDumpAt.get();
    }

    void dumpEdition(Edition edition, DumpFolder folder) {
        dumbData(folder, DumpedEdition.from(edition), "edition.json");
    }

    void dumpFaqEntries(DumpFolder folder) {
        var entries = faqEntryRepository.findPublishedOrdered().stream()
                .map(FaqEntryDto::from)
                .toList();
        dumbData(folder, entries, "/faq/entries.json");
    }

    void dumpPartners(DumpFolder folder) {
        var partners = partnerRepository.findPublished().stream()
                .map(PartnerDto::from)
                .toList();
        dumbData(folder, partners, "/partners/list.json");
    }

    void dumpPages(DumpFolder folder) {
        for (Page page : pageRepository.findAll()) {
            dumbData(folder, page.getContent(), "/pages/" + page.getId() + ".json");
        }
    }

    public void dumpAdmins(DumpFolder folder) {
        var users = userRepository.findAdmins().stream().map(PublicProfile::from).collect(toSet());
        dumbData(folder, users, "/users/search/admins.json");
    }

    public void dumpVolunteers(DumpFolder folder) {
        var users = userRepository.findVolunteers().stream().map(PublicProfile::from).collect(toSet());
        dumbData(folder, users, "/users/search/volunteers.json");
    }

    @Transactional
    public void dumpSpeakers(Edition edition, DumpFolder folder) {
        var speakers = PublicSpeaker.of(presentationRepository.findAcceptedIn(edition));
        dumpEachSpeaker(speakers, folder);
        dumbData(folder, speakers, "/users/search/speakers.json");
    }

    public void dumpEachSpeaker(Collection<PublicSpeaker> speakers, DumpFolder folder) {
        if (speakers == null) {
            return;
        }
        for (PublicSpeaker speaker : speakers) {
            dumbData(folder, speaker, "/users/" + speaker.id() + "/public.json");
        }
    }

    public void dumpAcceptedPresentations(Edition edition, DumpFolder folder) {
        List<Presentation> accepted = presentationRepository.findAcceptedIn(edition);
        List<InlinePresentationWithSpeakers> presentations = accepted.stream()
                .filter(p -> !p.isWorkshop())
                .map(InlinePresentationWithSpeakers::new)
                .sorted(Comparator.comparing(InlinePresentationWithSpeakers::sortableTitle))
                .collect(toList());
        dumbData(folder, presentations, "/presentations/accepted.json");
    }

    public void dumpAcceptedWorkshops(Edition edition, DumpFolder folder) {
        List<Presentation> accepted = presentationRepository.findAcceptedIn(edition);
        List<InlinePresentationWithSpeakers> workshops = accepted.stream()
                .filter(Presentation::isWorkshop)
                .map(InlinePresentationWithSpeakers::new)
                .sorted(Comparator.comparing(InlinePresentationWithSpeakers::sortableTitle))
                .collect(toList());
        dumbData(folder, workshops, "/workshops/accepted.json");
    }

    private void dumpNews(DumpFolder folder) {
        dumbData(folder, DumpedNews.from(newsEntryRepository.findPublicAt(Instant.now())), "news.json");
    }

    public void dumpAgendaByDay(Edition edition, DumpFolder folder) {
        if (dayRepository == null || timeSlotsRepository == null || roomRepository == null || agendaService == null) {
            // Agenda repositories not wired (e.g., in tests using legacy constructor) - skip dumping agenda.
            return;
        }
        var days = dayRepository.findAllIn(edition);
        if (days == null || days.isEmpty()) {
            return;
        }
        for (var day : days) {
            String dayId = day.getId();
            var timeSlots = timeSlotsRepository.findByDay(day).stream()
                    .sorted(Comparator.comparing(pl.confitura.jelatyna.conference.agenda.domain.TimeSlot::getDisplayOrder))
                    .map(InlineTimeSlot::from)
                    .toList();
            var rooms = roomRepository.findByDay(day).stream()
                    .sorted(Comparator.comparing(pl.confitura.jelatyna.conference.agenda.domain.Room::getDisplayOrder))
                    .map(InlineRoom::from)
                    .toList();
            var entries = agendaService.findByDayAndMerge(day).stream()
                    .map(InlineAgendaEntry::from)
                    .toList();

            var presentations = presentationRepository.findAcceptedIn(edition)
                    .stream()
                    .map(InlinePresentationWithSpeakers::new)
                    .toList();

            Map<Integer, List<InlineAgendaEntry>> byTimeSlot = entries.stream().collect(groupingBy(InlineAgendaEntry::timeSlotIndex));
            InlineAgenda agenda = new InlineAgenda(day.getDate(), timeSlots, rooms, presentations, entries, byTimeSlot);
            dumbData(folder, agenda, "/agenda/" + dayId + ".json");
        }
    }

    @SneakyThrows
    private void dumbData(DumpFolder folder, Object data, String targetPath) {
        folder.write(targetPath, objectMapper.writeValueAsString(data));
    }
}
