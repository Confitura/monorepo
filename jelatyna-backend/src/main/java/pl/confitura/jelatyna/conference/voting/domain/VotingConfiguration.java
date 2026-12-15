package pl.confitura.jelatyna.conference.voting.domain;

import java.time.Clock;
import java.time.Duration;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pl.confitura.jelatyna.platform.web.RateLimiter;

@Configuration
@EnableConfigurationProperties(VotingConfigurationProperties.class)
class VotingConfiguration {

    @Bean
    VoterIpsCleaner voterIpsCleaner(VoteRepository voteRepository) {
        return new VoterIpsCleaner(voteRepository);
    }

    // shortcut: kept in memory, so a restart resets it and it holds for one instance only; move it to the
    // database if the backend ever runs more than one.
    @Bean
    RateLimiter ballotRateLimiter(VotingConfigurationProperties properties) {
        return new RateLimiter(properties.getBallotsPerClientPerHour(), Duration.ofHours(1), Clock.systemUTC());
    }
}
