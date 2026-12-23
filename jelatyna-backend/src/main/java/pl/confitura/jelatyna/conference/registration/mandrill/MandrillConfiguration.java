package pl.confitura.jelatyna.conference.registration.mandrill;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import static pl.confitura.jelatyna.platform.Profiles.STAGING;

@Configuration
@Profile("!" + STAGING)
@EnableConfigurationProperties(MailConfigurationProperties.class)
class MandrillConfiguration {

    @Bean
    MandrillMailSender mandrillMailSender(MailConfigurationProperties properties) {
        return new MandrillMailSender(properties);
    }
}
