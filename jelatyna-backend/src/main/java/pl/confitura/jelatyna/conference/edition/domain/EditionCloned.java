package pl.confitura.jelatyna.conference.edition.domain;

/**
 * Published inside the transaction that creates {@code copy} from {@code source}: an {@code @EventListener} copies
 * into the copy what a new Edition starts from, and its failure rolls the copy back.
 */
public record EditionCloned(Edition source, Edition copy) {
}
