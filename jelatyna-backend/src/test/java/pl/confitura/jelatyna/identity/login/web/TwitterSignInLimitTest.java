package pl.confitura.jelatyna.identity.login.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletRequest;
import pl.confitura.jelatyna.BaseIntegrationTest;
import pl.confitura.jelatyna.platform.web.ClientLimit;

class TwitterSignInLimitTest extends BaseIntegrationTest {

    @Autowired
    ClientLimit twitterSignInLimit;

    @Test
    void startingASignInFromAnAddressOverTheLimitIsRefused() throws Exception {
        useUpTheLimitOf("198.51.100.21");

        mockMvc.perform(get("/login/twitter")
                        .param("redirect_uri", "https://app.confitura.pl/login/twitter")
                        .param("state", "the state")
                        .remoteAddress("198.51.100.21"))
                .andExpect(status().isTooManyRequests());
    }

    private void useUpTheLimitOf(String address) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(address);
        while (twitterSignInLimit.tryAcquire(request)) {
        }
    }
}
