package pl.confitura.jelatyna;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;
import pl.confitura.jelatyna.conference.dashboard.domain.NewsletterApi;
import pl.confitura.jelatyna.conference.presentation.domain.PresentationRepository;
import pl.confitura.jelatyna.conference.registration.domain.MailSender;
import pl.confitura.jelatyna.conference.registration.domain.MailSender.MailType;
import pl.confitura.jelatyna.conference.registration.domain.MessageInfo;
import pl.confitura.jelatyna.platform.web.WebConfiguration.CorsConfigurationProperties;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

// The shared staging site: SPRING_PROFILES_ACTIVE=staging and environment variables, without local or test.
@SpringBootTest
@ActiveProfiles("staging")
@ContextConfiguration(initializers = StagingProfileTest.StagingVariables.class)
@DirtiesContext
@ExtendWith(OutputCaptureExtension.class)
class StagingProfileTest {

    private static final String STAGING_DATABASE = "jelatyna_staging";
    private static final String PRODUCTION_DATABASE = "confitura";
    private static final PostgreSQLContainer postgres = BaseIntegrationTest.postgres;

    @TempDir
    static Path resourcesFolder;

    @Autowired
    ApplicationContext context;

    @Autowired
    MockMvc mockMvc;

    @Autowired
    PresentationRepository presentationRepository;

    @Autowired
    MailSender mailSender;

    @Autowired
    NewsletterApi newsletterApi;

    @BeforeAll
    static void createDatabases() throws SQLException {
        postgres.start();
        for (String database : new String[]{STAGING_DATABASE, PRODUCTION_DATABASE}) {
            execute(postgres.getDatabaseName(), "DROP DATABASE IF EXISTS " + database);
            execute(postgres.getDatabaseName(), "CREATE DATABASE " + database);
        }
    }

    @Test
    void startsWithDemoData() {
        assertThat(presentationRepository.countAccepted()).isPositive();
    }

    @Test
    void allowsTheOriginsFromTheEnvironment() {
        assertThat(context.getBean(CorsConfigurationProperties.class).getOrigins())
                .containsExactly("https://admin.example", "https://web.example");
    }

    @ParameterizedTest
    @ValueSource(strings = {"google", "twitter"})
    void fakeSignInStaysOnTheSite(String provider) throws Exception {
        mockMvc.perform(get("/login/" + provider)
                        .param("redirect_uri", "https://admin.example/login")
                        .param("state", "s"))
                .andExpect(header().string("Location", "/api/login/" + provider
                        + "/callback?code=testCode&state=s&redirect_uri=https%3A%2F%2Fadmin.example%2Flogin"));
    }

    @Test
    void callsNeitherMandrillNorListmonk() throws IOException {
        assertThat(Arrays.stream(context.getBeanDefinitionNames()).map(context::getType))
                .doesNotContainNull()
                .extracting(Class::getPackageName)
                .noneMatch(name -> name.endsWith(".mandrill") || name.endsWith(".listmonk"));
        assertThatCode(() -> mailSender.send(MailType.TICKET, new MessageInfo().setEmail("ann@example.com")))
                .doesNotThrowAnyException();
        assertThat(newsletterApi.getSubscribersCount()).isZero();
    }

    @Test
    void doesNotLogTheFakeAdminsToken(CapturedOutput output) {
        assertThat(output).contains("saved fake users").doesNotContain("fake admin token");
    }

    @ParameterizedTest
    @ValueSource(strings = {"SPRING_DATASOURCE_URL", "SPRING_DATASOURCE_USERNAME", "SPRING_DATASOURCE_PASSWORD",
            "APP_JWT_SECRETKEY", "APP_CORS_ORIGINS", "RESOURCES_RESOURCES_BASE_URL"})
    void refusesToStartWithoutAVariable(String variable) {
        Map<String, Object> variables = variables(STAGING_DATABASE);
        variables.remove(variable);

        assertThatThrownBy(() -> start(variables, "staging")).hasMessageContaining(variable);
    }

    @ParameterizedTest
    @ValueSource(strings = {"not-base64!", "dG9vLXNob3J0"})
    void refusesToStartWithAMalformedJwtSecret(String secret) {
        Map<String, Object> variables = variables(STAGING_DATABASE);
        variables.put("APP_JWT_SECRETKEY", secret);

        assertThatThrownBy(() -> start(variables, "staging")).hasRootCauseInstanceOf(JwtException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"staging", "fake-db"})
    void refusesToStartWithTheProdProfile(String profile) {
        assertThatThrownBy(() -> start(variables(STAGING_DATABASE), profile, "prod"))
                .hasMessageContaining("prod profile");
    }

    @Test
    void refusesToWipeADatabaseNotNamedStaging() throws SQLException {
        execute(PRODUCTION_DATABASE, "CREATE TABLE users AS SELECT 'Ann' AS name");

        assertThatThrownBy(() -> start(variables(PRODUCTION_DATABASE), "staging"))
                .hasRootCauseMessage("The staging profile wipes its database on every start, so the database's name "
                        + "must contain \"staging\"; this one is \"confitura\"");

        // Fails if the table is gone.
        execute(PRODUCTION_DATABASE, "SELECT name FROM users");
    }

    private static void start(Map<String, Object> variables, String... profiles) {
        new SpringApplicationBuilder(JelatynaApplication.class)
                .profiles(profiles)
                .initializers(context -> addVariables(context, variables))
                // Prod's JSON logging would stay on for the rest of the test run.
                .run("--server.port=0", "--logging.structured.format.console=")
                .close();
    }

    private static Map<String, Object> variables(String database) {
        return new HashMap<>(Map.of(
                "SPRING_DATASOURCE_URL", url(database),
                "SPRING_DATASOURCE_USERNAME", postgres.getUsername(),
                "SPRING_DATASOURCE_PASSWORD", postgres.getPassword(),
                "APP_JWT_SECRETKEY", "c3RhZ2luZy1wcm9maWxlLXRlc3Qtc2VjcmV0LWtleS0zMi1ieXRlcw==",
                "APP_CORS_ORIGINS", "https://admin.example,https://web.example",
                "RESOURCES_RESOURCES_BASE_URL", "https://api.example/api",
                "RESOURCES_FOLDER", resourcesFolder.toString()));
    }

    private static void addVariables(ConfigurableApplicationContext context, Map<String, Object> variables) {
        // Named like the real one so Boot maps the variable names to property names.
        context.getEnvironment().getPropertySources()
                .addFirst(new SystemEnvironmentPropertySource("test-systemEnvironment", variables));
    }

    private static void execute(String database, String sql) throws SQLException {
        try (Connection connection = DriverManager.getConnection(url(database), postgres.getUsername(), postgres.getPassword());
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static String url(String database) {
        return "jdbc:postgresql://%s:%d/%s".formatted(
                postgres.getHost(), postgres.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT), database);
    }

    static class StagingVariables implements ApplicationContextInitializer<ConfigurableApplicationContext> {
        @Override
        public void initialize(ConfigurableApplicationContext context) {
            addVariables(context, variables(STAGING_DATABASE));
        }
    }
}
