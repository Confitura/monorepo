package pl.confitura.jelatyna.conference.voting.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import pl.confitura.jelatyna.BaseIntegrationTest;
import pl.confitura.jelatyna.platform.web.ClientLimit;

@Transactional
class VoteBallotLimitTest extends BaseIntegrationTest {

    @Autowired
    ClientLimit ballotLimit;

    @Test
    void startingABallotFromAnAddressOverTheLimitIsRefused() throws Exception {
        useUpTheLimitOf("198.51.100.11");

        start("voter-elsewhere", "198.51.100.12").andExpect(status().isOk());
        start("next-voter", "198.51.100.11").andExpect(status().isTooManyRequests());
    }

    @Test
    void reopeningABallotIsNotLimited() throws Exception {
        start("first-voter", "198.51.100.13").andExpect(status().isOk());
        useUpTheLimitOf("198.51.100.13");

        start("first-voter", "198.51.100.13").andExpect(status().isOk());
    }

    private void useUpTheLimitOf(String address) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(address);
        while (ballotLimit.tryAcquire(request)) {
        }
    }

    private ResultActions start(String token, String address) throws Exception {
        return mockMvc.perform(post("/votes/start/" + token).remoteAddress(address));
    }
}
