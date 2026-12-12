package pl.confitura.jelatyna.conference.voting.domain;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties("voting")
class VotingConfigurationProperties {

    /**
     * New ballots one client address may start per hour. Reopening a ballot it already has doesn't count.
     * Leaves room for an office or meetup network where many voters share one address.
     */
    private int ballotsPerClientPerHour = 30;
}
