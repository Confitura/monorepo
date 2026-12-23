package pl.confitura.jelatyna.demo;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;
import pl.confitura.jelatyna.conference.dashboard.domain.NewsletterApi;
import pl.confitura.jelatyna.conference.registration.domain.MailSender;

import java.util.List;

import static pl.confitura.jelatyna.platform.Profiles.STAGING;

@Slf4j
@Configuration
@Profile(STAGING)
class StagingConfiguration {

    // Checked here because a missing one could go unnoticed: application.yml has a localhost database,
    // and property binding keeps an unresolved ${...} as text.
    private static final List<String> REQUIRED_VARIABLES = List.of(
            "SPRING_DATASOURCE_URL", "SPRING_DATASOURCE_USERNAME", "SPRING_DATASOURCE_PASSWORD",
            "APP_JWT_SECRETKEY", "APP_CORS_ORIGINS", "RESOURCES_RESOURCES_BASE_URL");

    @Bean
    static BeanFactoryPostProcessor requireVariables(Environment environment) {
        return beanFactory -> {
            List<String> missing = REQUIRED_VARIABLES.stream()
                    .filter(name -> !StringUtils.hasText(environment.getProperty(name)))
                    .toList();
            Assert.state(missing.isEmpty(), () -> "The staging profile needs these environment variables: " + missing);
        };
    }

    // These two replace Mandrill and Listmonk, whose configurations are off under staging.
    @Bean
    MailSender mailSender() {
        return (mailType, messageInfo) -> log.info("Not sending {} to {}: staging sends no mail",
                mailType, messageInfo.maskedEmail());
    }

    @Bean
    NewsletterApi newsletterApi() {
        return () -> 0;
    }
}
