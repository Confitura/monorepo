package pl.confitura.jelatyna.identity.login.providers.twitter;

import java.time.Clock;
import java.time.Duration;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pl.confitura.jelatyna.identity.login.domain.OAuthUserService;
import pl.confitura.jelatyna.platform.web.RateLimiter;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableConfigurationProperties(TwitterConfigurationProperties.class)
class TwitterConfiguration {

    @Bean
    TwitterService twitterService(OAuthUserService oauthUserService, TwitterConfigurationProperties properties,
                                  ObjectMapper mapper) {
        return new TwitterService(oauthUserService, properties, mapper);
    }

    // shortcut: kept in memory, so a restart resets it and it holds for one instance only; move it to the
    // database if the backend ever runs more than one.
    @Bean
    RateLimiter twitterSignInRateLimiter(TwitterConfigurationProperties properties) {
        return new RateLimiter(properties.getSignInsPerClientPerHour(), Duration.ofHours(1), Clock.systemUTC());
    }
}
