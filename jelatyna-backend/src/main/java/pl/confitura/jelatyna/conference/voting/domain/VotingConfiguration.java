package pl.confitura.jelatyna.conference.voting.domain;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pl.confitura.jelatyna.platform.web.ClientLimit;

@Configuration
@EnableConfigurationProperties(VotingConfigurationProperties.class)
class VotingConfiguration {

    @Bean
    VoterIpsCleaner voterIpsCleaner(VoteRepository voteRepository) {
        return new VoterIpsCleaner(voteRepository);
    }

    @Bean
    ClientLimit ballotLimit(VotingConfigurationProperties properties) {
        return new ClientLimit(properties.getBallotsPerClientPerHour());
    }
}
