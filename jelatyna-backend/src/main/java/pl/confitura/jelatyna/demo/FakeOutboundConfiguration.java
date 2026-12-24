package pl.confitura.jelatyna.demo;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import pl.confitura.jelatyna.conference.dashboard.domain.NewsletterApi;
import pl.confitura.jelatyna.conference.registration.domain.MailSender;

import static pl.confitura.jelatyna.platform.Profiles.FAKE_OUTBOUND;

// Replaces Mandrill and Listmonk, whose configurations are off under this profile.
@Slf4j
@Configuration
@Profile(FAKE_OUTBOUND)
class FakeOutboundConfiguration {

    @Bean
    MailSender mailSender() {
        return (mailType, messageInfo) -> log.info("Not sending {} to {}: the fake-outbound profile sends no mail",
                mailType, messageInfo.maskedEmail());
    }

    @Bean
    NewsletterApi newsletterApi() {
        return () -> 0;
    }
}
