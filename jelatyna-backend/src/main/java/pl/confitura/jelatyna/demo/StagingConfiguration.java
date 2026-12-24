package pl.confitura.jelatyna.demo;

import org.flywaydb.core.api.callback.BaseCallback;
import org.flywaydb.core.api.callback.Callback;
import org.flywaydb.core.api.callback.Context;
import org.flywaydb.core.api.callback.Event;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

import java.util.List;

import static pl.confitura.jelatyna.platform.Profiles.STAGING;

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

    // The environment variables could name production's database by mistake, so every clean checks it first.
    @Bean
    Callback requireStagingDatabase() {
        return new BaseCallback() {
            @Override
            public boolean supports(Event event, Context context) {
                return event == Event.BEFORE_CLEAN;
            }

            @Override
            public void handle(Event event, Context context) {
                String database = new JdbcTemplate(new SingleConnectionDataSource(context.getConnection(), true))
                        .queryForObject("SELECT current_database()", String.class);
                Assert.state(database.contains(STAGING), () -> "The staging profile wipes its database on every start, "
                        + "so the database's name must contain \"staging\"; this one is \"" + database + "\"");
            }
        };
    }
}
