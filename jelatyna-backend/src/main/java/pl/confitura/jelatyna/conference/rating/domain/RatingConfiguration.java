package pl.confitura.jelatyna.conference.rating.domain;

import java.time.Clock;
import java.time.Duration;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pl.confitura.jelatyna.conference.agenda.domain.DayRepository;
import pl.confitura.jelatyna.conference.presentation.domain.PresentationRepository;
import pl.confitura.jelatyna.platform.web.RateLimiter;

@Configuration
@EnableConfigurationProperties(RatingConfigurationProperties.class)
class RatingConfiguration {

    @Bean
    RatingService ratingService(PresentationRepository repository, RateRepository rateRepository) {
        return new RatingService(repository, rateRepository);
    }

    @Bean
    RatingWindowService ratingWindowService(DayRepository dayRepository) {
        return new RatingWindowService(dayRepository);
    }

    // shortcut: kept in memory, so a restart resets it and it holds for one instance only; move it to the
    // database if the backend ever runs more than one.
    @Bean
    RateLimiter ratingRateLimiter(RatingConfigurationProperties properties) {
        return new RateLimiter(properties.getRatingsPerClientPerHour(), Duration.ofHours(1), Clock.systemUTC());
    }
}
