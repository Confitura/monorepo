package pl.confitura.jelatyna.conference.edition.domain;

/** Something an Edition owns, such as its talks or agenda entries; an Edition that owns any can't be deleted. */
public interface EditionContent {

    boolean existsByEdition(Edition edition);
}
