package pl.confitura.jelatyna.conference.presentation.domain;

/**
 * Published inside the transaction that deletes the talk or workshop {@code presentationId}, before it goes: an
 * {@code @EventListener} deletes what the talk owns that would otherwise stop the delete, such as its votes.
 */
public record PresentationDeleted(String presentationId) {
}
