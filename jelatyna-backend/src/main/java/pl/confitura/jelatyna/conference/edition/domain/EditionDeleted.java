package pl.confitura.jelatyna.conference.edition.domain;

/**
 * Published inside the transaction that deletes {@code edition}, before it goes: an {@code @EventListener} deletes
 * what the Edition owns that doesn't stop the delete, such as its empty agenda grid.
 */
public record EditionDeleted(Edition edition) {
}
