package pl.confitura.jelatyna.identity.login.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.github.scribejava.core.model.OAuth1AccessToken;
import com.github.scribejava.core.model.OAuth1RequestToken;
import pl.confitura.jelatyna.BaseIntegrationTest;
import pl.confitura.jelatyna.identity.login.domain.OAuthUserService;
import pl.confitura.jelatyna.identity.login.providers.twitter.TwitterConfigurationProperties;
import pl.confitura.jelatyna.identity.login.providers.twitter.TwitterService;
import pl.confitura.jelatyna.identity.user.domain.Login;
import pl.confitura.jelatyna.identity.user.domain.LoginRepository;
import pl.confitura.jelatyna.identity.user.domain.TokenService;
import pl.confitura.jelatyna.identity.user.domain.User;
import pl.confitura.jelatyna.identity.user.domain.UserRepository;
import pl.confitura.jelatyna.identity.user.web.SecurityHelper;
import pl.confitura.jelatyna.platform.security.OAuthCallbackContextHolder;
import pl.confitura.jelatyna.platform.web.ClientLimit;
import tools.jackson.databind.ObjectMapper;

/** X sign-ins up to the User they reach; only X's own answers are canned. */
class TwitterAccountIdSignInTest extends BaseIntegrationTest {

    @Autowired
    private OAuthUserService oauthUserService;
    @Autowired
    private TwitterConfigurationProperties properties;
    @Autowired
    private ObjectMapper mapper;
    @Autowired
    private TokenService tokenService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private LoginRepository loginRepository;

    // Above 2^53, like the ids X gives accounts today.
    private final String accountId = "1" + ThreadLocalRandom.current().nextLong(100_000_000_000_000_000L, 1_000_000_000_000_000_000L);

    @Test
    void theSameAccountIdUnderANewScreenNameReachesTheSameUser() throws Exception {
        signIn(accountId, "first_name").andExpect(status().isPermanentRedirect());
        User user = userSigningInWith(accountId);

        signIn(accountId, "second_name").andExpect(status().isPermanentRedirect());

        assertThat(userSigningInWith(accountId).getId()).isEqualTo(user.getId());
        assertThat(usersWithTwitter("first_name")).isEqualTo(1);
        assertThat(usersWithTwitter("second_name")).isZero();
    }

    // Under another screen name than the stored one: the waiting Login may still be this person's.
    @Test
    void anUnknownAccountIdIsRefusedWhileALoginWaitsForItsAccountId() throws Exception {
        User owner = userRepository.save(new User().setName("Owner"));
        Login waiting = loginRepository.save(new Login(owner, "twitter", "@" + UUID.randomUUID()));
        try {
            signIn(accountId, "renamed_owner")
                    .andExpect(status().isConflict())
                    .andExpect(content().string(TwitterLoginController.LOGIN_NOT_MIGRATED));

            assertThat(loginRepository.findByProviderAndExternalId("twitter", accountId)).isEmpty();
            assertThat(usersWithTwitter("renamed_owner")).isZero();
        } finally {
            loginRepository.delete(waiting);
        }
    }

    @Test
    void aMigratedLoginSignsInWhileAnotherWaitsForItsAccountId() throws Exception {
        User owner = userRepository.save(new User().setName("Owner"));
        Login waiting = loginRepository.save(new Login(owner, "twitter", "@" + UUID.randomUUID()));
        loginRepository.save(new Login(owner, "twitter", accountId));
        try {
            signIn(accountId, "migrated_owner").andExpect(status().isPermanentRedirect());

            assertThat(usersWithTwitter("migrated_owner")).isZero();
        } finally {
            loginRepository.delete(waiting);
        }
    }

    private ResultActions signIn(String accountId, String screenName) throws Exception {
        TwitterService twitter = new TwitterService(oauthUserService, properties, mapper) {
            @Override
            public OAuth1AccessToken getAccessToken(OAuth1RequestToken token, String verifier) {
                return new OAuth1AccessToken("access-token", "access-secret");
            }

            @Override
            protected String fetchProfile(OAuth1AccessToken accessToken) {
                return """
                        {"id": %1$s, "id_str": "%1$s", "name": "Jane", "screen_name": "%2$s"}
                        """.formatted(accountId, screenName);
            }
        };
        OAuthCallbackContextHolder holder = new OAuthCallbackContextHolder();
        holder.setContext("request-token", "request-secret", "state");
        return MockMvcBuilders
                .standaloneSetup(new TwitterLoginController(holder, twitter, tokenService, new ClientLimit(1)))
                .build()
                .perform(get("/login/twitter/callback")
                        .param("oauth_token", "request-token")
                        .param("oauth_verifier", "verifier"));
    }

    private User userSigningInWith(String accountId) {
        return loginRepository.findByProviderAndExternalId("twitter", accountId).orElseThrow().getUser();
    }

    private long usersWithTwitter(String screenName) {
        SecurityHelper.asAdmin();
        return userRepository.findAll().stream().filter(user -> screenName.equals(user.getTwitter())).count();
    }
}
