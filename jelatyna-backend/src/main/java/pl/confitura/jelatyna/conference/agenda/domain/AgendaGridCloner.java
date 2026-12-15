package pl.confitura.jelatyna.conference.agenda.domain;

import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import pl.confitura.jelatyna.conference.edition.domain.EditionCloned;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/** Copies an Edition's agenda grid, its Days with their rooms and time slots but no agenda entries, into its clone. */
@RequiredArgsConstructor
class AgendaGridCloner {

    private static final ZoneId WARSAW = ZoneId.of("Europe/Warsaw");

    private final DayRepository dayRepository;
    private final RoomRepository roomRepository;
    private final TimeSlotsRepository timeSlotsRepository;

    // A Day keeps its id, which the webpage hardcodes, and its distance from the conference start.
    @EventListener
    public void copyTheAgendaGrid(EditionCloned event) {
        LocalDate sourceStart = LocalDate.ofInstant(event.source().getConferenceStart(), WARSAW);
        LocalDate copyStart = LocalDate.ofInstant(event.copy().getConferenceStart(), WARSAW);
        for (Day day : dayRepository.findAllIn(event.source())) {
            Day copy = dayRepository.save(new Day()
                    .setId(day.getId())
                    .setLabel(day.getLabel())
                    .setDisplayOrder(day.getDisplayOrder())
                    .setDate(copyStart.plusDays(ChronoUnit.DAYS.between(sourceStart, day.getDate())))
                    .setEdition(event.copy()));
            for (Room room : roomRepository.findByDay(day)) {
                roomRepository.save(new Room()
                        .setId(UUID.randomUUID().toString())
                        .setLabel(room.getLabel())
                        .setDisplayOrder(room.getDisplayOrder())
                        .setDay(copy));
            }
            for (TimeSlot slot : timeSlotsRepository.findByDay(day)) {
                timeSlotsRepository.save(new TimeSlot()
                        .setId(copy, slot.getDisplayOrder())
                        .setStart(slot.getStart())
                        .setEnd(slot.getEnd())
                        .setForAllRooms(slot.isForAllRooms()));
            }
        }
    }
}
