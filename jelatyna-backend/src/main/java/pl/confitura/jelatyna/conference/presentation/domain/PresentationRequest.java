package pl.confitura.jelatyna.conference.presentation.domain;

import jakarta.validation.constraints.Size;

// Title, level and language fit their varchar(255) columns; the descriptions leave room
// well above the longest published talk.
public record PresentationRequest(
        @Size(max = 255) String title,
        @Size(max = 5000) String shortDescription,
        @Size(max = 20000) String description,
        @Size(max = 255) String level,
        @Size(max = 255) String language,
        @Size(max = 20) String[] tags
) {
}
