package pl.confitura.jelatyna.conference.presentation.web;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import pl.confitura.jelatyna.conference.edition.domain.EditionRepository;
import pl.confitura.jelatyna.conference.presentation.domain.Presentation;
import pl.confitura.jelatyna.conference.presentation.domain.PresentationRepository;
import pl.confitura.jelatyna.conference.presentation.domain.Tag;
import pl.confitura.jelatyna.conference.presentation.domain.TagRepository;
import pl.confitura.jelatyna.identity.user.domain.Security;
import pl.confitura.jelatyna.identity.user.domain.User;
import pl.confitura.jelatyna.identity.user.domain.UserRepository;

import static java.util.stream.Collectors.toList;

@RequiredArgsConstructor
@RestController
public class PresentationController {

    private final PresentationRepository repository;
    private final UserRepository userRepository;
    private final TagRepository tagRepository;
    private final EditionRepository editionRepository;
    private final Security security;


    @PreAuthorize("@presentationSecurity.presentationOwnedByUser(#presentationId) || @security.isAdmin()")
    @GetMapping("/presentations/{presentationId}/cospeakers")
    public ResponseEntity<Set<CospeakerDto>> getCospeakers(@PathVariable String presentationId) {
        Set<CospeakerDto> cospeakers = this.repository.findById(presentationId).getSpeakers().stream()
                .map(CospeakerDto::from)
                .collect(Collectors.toSet());
        return ResponseEntity.ok(cospeakers);
    }

    @PreAuthorize("(@presentationSecurity.presentationOwnedByUser(#presentationId) || @security.isAdmin())"
            + " && @presentationSecurity.canChangePresentation(#presentationId)")
    @DeleteMapping("/presentations/{presentationId}/cospeakers/{id:.+}")
    public ResponseEntity<?> removeCospeaker(@PathVariable String presentationId, @PathVariable String id) {
        Presentation presentation = this.repository.findById(presentationId);
        if (presentation.getSpeakers().size() == 1) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Presentation needs at least one speaker!");
        }
        presentation.setSpeakers(removeCospeakerById(id, presentation.getSpeakers()));
        repository.save(presentation);
        return ResponseEntity.ok().build();
    }

    @PreAuthorize("(@presentationSecurity.presentationOwnedByUser(#presentationId) || @security.isAdmin())"
            + " && @presentationSecurity.canChangePresentation(#presentationId)")
    @PostMapping("/presentations/{presentationId}/cospeakers/{email:.+}")
    @Transactional
    public ResponseEntity<?> addCospeaker(@PathVariable String presentationId, @PathVariable String email) {
        User user = this.userRepository.findByEmail(email);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }

        Presentation presentation = this.repository.findById(presentationId);
        if (presentation.hasCospeaker(email)) {
            String reason = user.getId().equals(security.getUserId())
                    ? "You cannot add yourself as a speaker!"
                    : "This speaker is already added to this presentation";
            return ResponseEntity.status(HttpStatus.CONFLICT).body(reason);
        }
        presentation.getSpeakers().add(user);
        return ResponseEntity.ok(CospeakerDto.from(user));
    }

    private Set<User> removeCospeakerById(String id, Set<User> cospeakers) {
        return cospeakers.stream().filter(it -> !it.getId().equalsIgnoreCase(id)).collect(Collectors.toSet());
    }

    @GetMapping("/presentations/{presentationId}/rating-enabled")
    public ResponseEntity<RatingEnabledResponse> getRatingEnabled(@PathVariable String presentationId) {
        Presentation presentation = repository.findById(presentationId);
        if (presentation == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(new RatingEnabledResponse(presentation.isRatingEnabled()));
    }

    public record RatingEnabledResponse(boolean ratingEnabled) {
    }

    @GetMapping("/tags")
    public ResponseEntity<List<Tag>> getAllTags() {
        return ResponseEntity.ok(tagRepository.findAll());
    }

    /**
     * Admins get every talk and workshop of the given year's Edition, the Current one without a year; everyone
     * else gets the accepted ones and may not name a year.
     */
    @PreAuthorize("#year == null || @security.isAdmin()")
    @GetMapping("/presentations")
    public ResponseEntity<List<FullPresentation>> getAllPresentations(@RequestParam(required = false) Integer year) {
        List<Presentation> presentations = security.isAdmin()
                ? repository.findByEdition(editionRepository.findByYearOrCurrent(year)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)))
                : repository.findAccepted();
        return ResponseEntity.ok(presentations.stream().map(FullPresentation::new).collect(toList()));
    }
}
