package pl.confitura.jelatyna.demo;

import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.Assert;
import pl.confitura.jelatyna.conference.agenda.domain.AgendaRepository;
import pl.confitura.jelatyna.conference.agenda.domain.DayRepository;
import pl.confitura.jelatyna.conference.agenda.domain.RoomRepository;
import pl.confitura.jelatyna.conference.agenda.domain.TimeSlotsRepository;
import pl.confitura.jelatyna.conference.edition.domain.EditionRepository;
import pl.confitura.jelatyna.conference.presentation.domain.PresentationRepository;
import pl.confitura.jelatyna.identity.user.domain.UserRepository;

import static pl.confitura.jelatyna.platform.Profiles.FAKE_DB;
import static pl.confitura.jelatyna.platform.Profiles.STAGING;

@Configuration
@Profile(FAKE_DB)
class FakeDbConfiguration {

    // A post-processor runs before any other bean exists, so before anything connects to the database.
    @Bean
    static BeanFactoryPostProcessor refuseProd(Environment environment) {
        return beanFactory -> Assert.state(!environment.matchesProfiles("prod"),
                "The fake-db profile wipes the database on every start, so it never starts with the prod profile");
    }

    // The fake-data seeders insert unconditionally, so every start needs an empty schema.
    // Clean is enabled only in application-fake-db.yml; Flyway refuses it everywhere else.
    @Bean
    FlywayMigrationStrategy cleanThenMigrate(Environment environment) {
        return flyway -> {
            if (environment.matchesProfiles(STAGING)) {
                requireStagingDatabase(flyway);
            }
            flyway.clean();
            flyway.migrate();
        };
    }

    // Staging gets its database from environment variables, which could name production's by mistake.
    private static void requireStagingDatabase(Flyway flyway) {
        String database = new JdbcTemplate(flyway.getConfiguration().getDataSource())
                .queryForObject("SELECT current_database()", String.class);
        Assert.state(database.contains(STAGING), () -> "The staging profile wipes its database on every start, "
                + "so the database's name must contain \"staging\"; this one is \"" + database + "\"");
    }

    @Bean
    AgendaInitializer agendaInitializer(DayRepository dayRepository, RoomRepository roomRepository,
                                        TimeSlotsRepository timeSlotsRepository, EditionRepository editionRepository) {
        return new AgendaInitializer(dayRepository, roomRepository, timeSlotsRepository, editionRepository);
    }

    @Bean
    @DependsOn("agendaInitializer")
    FakePresentations fakePresentations(UserRepository userRepository, PresentationRepository presentationRepository,
                                        AgendaRepository agendaRepository, DayRepository dayRepository,
                                        TimeSlotsRepository timeSlotsRepository, RoomRepository roomRepository,
                                        EditionRepository editionRepository) {
        return new FakePresentations(userRepository, presentationRepository, agendaRepository, dayRepository,
                timeSlotsRepository, roomRepository, editionRepository);
    }
}
