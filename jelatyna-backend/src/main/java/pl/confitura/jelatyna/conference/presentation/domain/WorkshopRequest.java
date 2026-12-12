package pl.confitura.jelatyna.conference.presentation.domain;

import jakarta.validation.constraints.Size;

// The same limits as PresentationRequest.
public record WorkshopRequest(
        @Size(max = 255) String title,
        @Size(max = 5000) String shortDescription,
        @Size(max = 20000) String description,
        @Size(max = 255) String level,
        @Size(max = 255) String language,
        @Size(max = 20) String[] tags,
        Boolean isFree,
        Double expectedPrice,
        Integer durationInMinutes,
        Integer maxGroupSize
) {
}
