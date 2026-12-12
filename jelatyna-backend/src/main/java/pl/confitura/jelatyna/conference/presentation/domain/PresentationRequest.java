package pl.confitura.jelatyna.conference.presentation.domain;

import jakarta.validation.constraints.Size;

public record PresentationRequest(
        @Size(max = TITLE_MAX) String title,
        @Size(max = SHORT_DESCRIPTION_MAX) String shortDescription,
        @Size(max = DESCRIPTION_MAX) String description,
        @Size(max = LEVEL_MAX) String level,
        @Size(max = LANGUAGE_MAX) String language,
        @Size(max = TAGS_MAX) String[] tags
) {
    // 255 is the varchar column length.
    public static final int TITLE_MAX = 255, SHORT_DESCRIPTION_MAX = 5000, DESCRIPTION_MAX = 20000,
            LEVEL_MAX = 255, LANGUAGE_MAX = 255, TAGS_MAX = 20;
}
