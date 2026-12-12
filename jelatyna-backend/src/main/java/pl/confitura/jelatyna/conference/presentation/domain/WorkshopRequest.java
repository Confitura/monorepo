package pl.confitura.jelatyna.conference.presentation.domain;

import jakarta.validation.constraints.Size;

public record WorkshopRequest(
        @Size(max = PresentationRequest.TITLE_MAX) String title,
        @Size(max = PresentationRequest.SHORT_DESCRIPTION_MAX) String shortDescription,
        @Size(max = PresentationRequest.DESCRIPTION_MAX) String description,
        @Size(max = PresentationRequest.LEVEL_MAX) String level,
        @Size(max = PresentationRequest.LANGUAGE_MAX) String language,
        @Size(max = PresentationRequest.TAGS_MAX) String[] tags,
        Boolean isFree,
        Double expectedPrice,
        Integer durationInMinutes,
        Integer maxGroupSize
) {
}
