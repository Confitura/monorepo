package pl.confitura.jelatyna.conference.rating.domain;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties("rating")
class RatingConfigurationProperties {

    /**
     * New ratings one client address may send per hour. Changing a rating it already sent doesn't count.
     * High because everyone on the venue's Wi-Fi shares one address, and a full room rates the talk it just saw at once.
     */
    private int ratingsPerClientPerHour = 500;
}
