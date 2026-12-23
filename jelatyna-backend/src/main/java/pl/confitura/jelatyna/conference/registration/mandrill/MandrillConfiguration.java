package pl.confitura.jelatyna.conference.registration.mandrill;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import static pl.confitura.jelatyna.platform.Profiles.FAKE_OUTBOUND;

@Configuration
@Profile("!" + FAKE_OUTBOUND)
@EnableConfigurationProperties(MailConfigurationProperties.class)
class MandrillConfiguration {

    @Bean
    MandrillMailSender mandrillMailSender(MailConfigurationProperties properties) {
        return new MandrillMailSender(properties);
    }
}
