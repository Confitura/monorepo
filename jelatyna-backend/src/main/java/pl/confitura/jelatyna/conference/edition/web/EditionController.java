package pl.confitura.jelatyna.conference.edition.web;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.confitura.jelatyna.conference.edition.domain.Edition;
import pl.confitura.jelatyna.conference.edition.domain.EditionCloned;
import pl.confitura.jelatyna.conference.edition.domain.EditionContent;
import pl.confitura.jelatyna.conference.edition.domain.EditionDeleted;
import pl.confitura.jelatyna.conference.edition.domain.EditionMadeCurrent;
import pl.confitura.jelatyna.conference.edition.domain.EditionRepository;
import pl.confitura.jelatyna.platform.security.JelatynaPrincipal;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;

/**
 * Lets admins manage Editions; every endpoint is admin-only. The backend needs exactly one Current Edition, so
 * only {@link #makeEditionCurrent} changes which one it is: a new Edition is never current, an update keeps
 * whether it is, and the current one is never deleted.
 */
@RestController
@RequestMapping("/editions")
@PreAuthorize("@security.isAdmin()")
@RequiredArgsConstructor
@Slf4j
public class EditionController {

    private static final ZoneId WARSAW = ZoneId.of("Europe/Warsaw");

    private final EditionRepository repository;
    private final List<EditionContent> contents;
    private final TransactionTemplate transactionTemplate;
    private final ApplicationEventPublisher events;

    /** Every Edition, newest year first. */
    @GetMapping
    public List<EditionDto> getAllEditions() {
        return repository.findAllByOrderByYearDesc().stream().map(EditionDto::from).toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<EditionDto> getEdition(@PathVariable String id) {
        Edition edition = repository.findById(id);
        return edition == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(EditionDto.from(edition));
    }

    /** A new Edition is never current. */
    @PostMapping
    public ResponseEntity<EditionDto> createEdition(@RequestBody EditionRequest request) {
        if (request.year() == null || !isValid(request)) {
            return ResponseEntity.badRequest().build();
        }
        if (repository.existsByYear(request.year())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(EditionDto.from(repository.save(newEdition(request))));
    }

    /**
     * Creates a new Edition from the request, as {@link #createEdition} does, with a copy of the source Edition's
     * agenda grid: in one transaction, {@link EditionCloned} listeners copy it, so a failed copy leaves no Edition.
     */
    @PostMapping("/{id}/clone")
    public ResponseEntity<EditionDto> cloneEdition(@PathVariable String id, @RequestBody EditionRequest request) {
        Edition source = repository.findById(id);
        if (source == null) {
            return ResponseEntity.notFound().build();
        }
        if (request.year() == null || !isValid(request)) {
            return ResponseEntity.badRequest().build();
        }
        if (repository.existsByYear(request.year())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
        Edition clone = transactionTemplate.execute(status -> {
            Edition saved = repository.save(newEdition(request));
            events.publishEvent(new EditionCloned(source, saved));
            return saved;
        });
        return ResponseEntity.status(HttpStatus.CREATED).body(EditionDto.from(clone));
    }

    private static Edition newEdition(EditionRequest request) {
        return new Edition()
                .setYear(request.year())
                .setName(request.name())
                .setConferenceStart(request.conferenceStart())
                .setLastDay(request.lastDay())
                .setC4pStart(request.c4pStart())
                .setC4pEnd(request.c4pEnd())
                .setV4pStart(request.v4pStart())
                .setV4pEnd(request.v4pEnd());
    }

    /**
     * Replaces the name, conference dates, C4P and vote-for-papers periods, so a null C4P date closes the C4P and
     * a null vote-for-papers date leaves voting open on that side. The year can't change,
     * and neither does whether the Edition is current.
     */
    @PutMapping("/{id}")
    public ResponseEntity<EditionDto> updateEdition(@PathVariable String id, @RequestBody EditionRequest request) {
        Edition edition = repository.findById(id);
        if (edition == null) {
            return ResponseEntity.notFound().build();
        }
        if (!Objects.equals(request.year(), edition.getYear()) || !isValid(request)) {
            return ResponseEntity.badRequest().build();
        }
        edition.setName(request.name())
                .setConferenceStart(request.conferenceStart())
                .setLastDay(request.lastDay())
                .setC4pStart(request.c4pStart())
                .setC4pEnd(request.c4pEnd())
                .setV4pStart(request.v4pStart())
                .setV4pEnd(request.v4pEnd());
        return ResponseEntity.ok(EditionDto.from(repository.save(edition)));
    }

    /**
     * Refused while the Edition is current or owns a talk, workshop or agenda entry. Its agenda grid, empty then,
     * goes with it in one transaction through {@link EditionDeleted}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEdition(@PathVariable String id) {
        Edition edition = repository.findById(id);
        if (edition == null) {
            return ResponseEntity.notFound().build();
        }
        if (edition.isCurrent() || contents.stream().anyMatch(content -> content.existsByEdition(edition))) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
        transactionTemplate.executeWithoutResult(status -> {
            events.publishEvent(new EditionDeleted(edition));
            repository.deleteById(id);
        });
        return ResponseEntity.noContent().build();
    }

    /**
     * Makes the Edition current (ADR-0004). In one transaction {@link EditionMadeCurrent} listeners run (voting
     * clears the previous Current Edition's voter IP addresses) and the previous Edition stops being current; once
     * it commits, a listener writes the dumps into the new Edition's folder. Refused for the Edition that is
     * already current, which would clear nothing and dump for no reason.
     */
    @PostMapping("/{id}/make-current")
    public ResponseEntity<EditionDto> makeEditionCurrent(@AuthenticationPrincipal JelatynaPrincipal principal,
                                                         @PathVariable String id) {
        Edition edition = repository.findById(id);
        if (edition == null) {
            return ResponseEntity.notFound().build();
        }
        if (edition.isCurrent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
        Edition previous = repository.findCurrent();
        transactionTemplate.executeWithoutResult(status -> {
            events.publishEvent(new EditionMadeCurrent(previous, edition));
            // At most one Edition can be current, so the previous one stops being current first.
            repository.saveAndFlush(previous.setCurrent(false));
            repository.save(edition.setCurrent(true));
        });
        // Ids only: no IP addresses or emails in the logs.
        log.atInfo().setMessage("Made an Edition current")
                .addKeyValue("actorUserId", principal.getId())
                .addKeyValue("previousEditionId", previous.getId())
                .addKeyValue("editionId", edition.getId())
                .log();
        return ResponseEntity.ok(EditionDto.from(edition));
    }

    /**
     * Whether the request has a name and the conference dates, with the last day no earlier than the
     * conference starts in Warsaw, and any C4P or vote-for-papers period ending after it starts.
     */
    private static boolean isValid(EditionRequest request) {
        if (request.name() == null || request.conferenceStart() == null || request.lastDay() == null) {
            return false;
        }
        return endsAfterItStarts(request.c4pStart(), request.c4pEnd())
                && endsAfterItStarts(request.v4pStart(), request.v4pEnd())
                && !request.lastDay().isBefore(LocalDate.ofInstant(request.conferenceStart(), WARSAW));
    }

    private static boolean endsAfterItStarts(Instant start, Instant end) {
        return start == null || end == null || end.isAfter(start);
    }
}
