package pl.confitura.jelatyna.conference.edition.domain;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;
import java.util.Optional;

public interface EditionRepository extends Repository<Edition, String> {

    @PreAuthorize("@security.isAdmin()")
    Edition save(Edition edition);

    @PreAuthorize("@security.isAdmin()")
    Edition saveAndFlush(Edition edition);

    @Query("SELECT e FROM Edition e WHERE e.current = true")
    Edition findCurrent();

    Edition findById(String id);

    boolean existsByYear(int year);

    Optional<Edition> findByYear(int year);

    // The Current Edition when no year is given; empty when no Edition has the given year.
    default Optional<Edition> findByYearOrCurrent(Integer year) {
        return year == null ? Optional.of(findCurrent()) : findByYear(year);
    }

    List<Edition> findAllByOrderByYearDesc();

    // The speaker homepage's Editions: the Current one and every one the user has a talk or workshop in.
    @Query("SELECT e FROM Edition e WHERE e.current = true OR EXISTS"
            + " (SELECT p FROM Presentation p JOIN p.speakers s WHERE p.edition = e AND s.id = :userId)"
            + " ORDER BY e.year DESC")
    List<Edition> findCurrentAndSpokenInBy(String userId);

    @PreAuthorize("@security.isAdmin()")
    void deleteById(String id);
}
