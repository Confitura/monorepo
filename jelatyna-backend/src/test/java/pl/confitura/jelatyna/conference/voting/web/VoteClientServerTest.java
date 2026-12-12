package pl.confitura.jelatyna.conference.voting.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import pl.confitura.jelatyna.BaseIntegrationTest;
import pl.confitura.jelatyna.conference.voting.domain.Vote;
import pl.confitura.jelatyna.conference.voting.domain.VoteRepository;

// A real server, because Tomcat reads the forwarded headers and MockMvc doesn't run Tomcat.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class VoteClientServerTest extends BaseIntegrationTest {

    private static final String TOKEN = "voter-behind-the-proxy";

    @LocalServerPort
    private int port;

    @Autowired
    private VoteRepository voteRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void deleteVotes() {
        jdbcTemplate.update("DELETE FROM vote WHERE token = ?", TOKEN);
    }

    @Test
    void aVoteRecordsTheAddressTheProxyReportsNotOneTheClientSent() throws Exception {
        // The test connects from 127.0.0.1, a private address like the proxy's in front of the backend.
        // Traefik replaces the client's X-Forwarded-For by default; a proxy that keeps it appends the
        // address it saw, and only that last hop may count.
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/votes/start/" + TOKEN))
                .header("X-Forwarded-For", "198.51.100.1, 203.0.113.7")
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<Void> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.discarding());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(voteRepository.findAllForTokenInCurrentEdition(TOKEN))
                .isNotEmpty()
                .extracting(Vote::getClient)
                .containsOnly("203.0.113.7");
    }
}
