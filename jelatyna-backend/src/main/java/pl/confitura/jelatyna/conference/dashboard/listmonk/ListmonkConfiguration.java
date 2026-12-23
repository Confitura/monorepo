package pl.confitura.jelatyna.conference.dashboard.listmonk;

import com.eventuallycoding.listmonk.ListmonkClient;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import pl.confitura.jelatyna.conference.dashboard.domain.NewsletterApi;

import static pl.confitura.jelatyna.platform.Profiles.FAKE_OUTBOUND;

@Configuration
@RequiredArgsConstructor
@Profile("!test & !" + FAKE_OUTBOUND)
@EnableConfigurationProperties(ListmonkConfiguration.ListMonkConfigurationProperties.class)
public class ListmonkConfiguration {

    private final ListMonkConfigurationProperties properties;

    ListmonkClient listmonkClient() {
        return new ListmonkClient(
                properties.baseUrl(),
                properties.username(),
                properties.password(),
                false,
                60L,
                60L
        );
    }

    @Bean
    NewsletterApi listMonk() {
        return new ListmonkApi(listmonkClient());
    }

    @ConfigurationProperties(prefix = "listmonk")
    public record ListMonkConfigurationProperties(
            String baseUrl,
            String username,
            String password) {

    }
}
