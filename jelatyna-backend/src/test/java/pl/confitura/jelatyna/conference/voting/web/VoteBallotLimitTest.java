package pl.confitura.jelatyna.conference.voting.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import pl.confitura.jelatyna.BaseIntegrationTest;

@Transactional
@TestPropertySource(properties = "voting.ballots-per-client-per-hour=2")
// Its own context; closing it after the class frees its connections, as the shared container's are all in use.
@DirtiesContext
class VoteBallotLimitTest extends BaseIntegrationTest {

    // Each test starts from its own address, so the limit used up by one doesn't refuse the next.
    @Test
    void startingMoreBallotsThanTheLimitFromOneAddressIsRefused() throws Exception {
        start("first-voter", "198.51.100.1").andExpect(status().isOk());
        start("second-voter", "198.51.100.1").andExpect(status().isOk());
        start("voter-elsewhere", "198.51.100.2").andExpect(status().isOk());

        start("third-voter", "198.51.100.1").andExpect(status().isTooManyRequests());
    }

    @Test
    void reopeningABallotIsNotLimited() throws Exception {
        start("first-voter", "198.51.100.3").andExpect(status().isOk());
        start("second-voter", "198.51.100.3").andExpect(status().isOk());

        start("first-voter", "198.51.100.3").andExpect(status().isOk());
    }

    private ResultActions start(String token, String address) throws Exception {
        return mockMvc.perform(post("/votes/start/" + token).with(request -> {
            request.setRemoteAddr(address);
            return request;
        }));
    }
}
