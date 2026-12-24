package pl.confitura.jelatyna.identity.login.providers.twitter;

import static com.github.scribejava.core.model.Verb.GET;

import lombok.extern.slf4j.Slf4j;

import tools.jackson.databind.ObjectMapper;
import com.github.scribejava.apis.TwitterApi;
import com.github.scribejava.core.builder.ServiceBuilder;
import com.github.scribejava.core.model.OAuth1AccessToken;
import com.github.scribejava.core.model.OAuth1RequestToken;
import com.github.scribejava.core.model.OAuthRequest;
import com.github.scribejava.core.model.Response;
import com.github.scribejava.core.oauth.OAuth10aService;
import pl.confitura.jelatyna.identity.login.domain.LoginNotMigratedException;
import pl.confitura.jelatyna.identity.login.domain.OAuthUserService;
import pl.confitura.jelatyna.identity.user.domain.User;

@Slf4j
public class TwitterService {
    private ObjectMapper mapper;
    private OAuth10aService service;
    private OAuthUserService oauthUserService;

    public TwitterService(OAuthUserService oauthUserService, TwitterConfigurationProperties properties, ObjectMapper mapper) {
        this.oauthUserService = oauthUserService;
        this.mapper = mapper;
        this.service = new ServiceBuilder(properties.getApiKey())
                .apiSecret(properties.getApiSecret())
                .callback(properties.getCallback())
                .build(TwitterApi.instance());
    }

    public OAuth1RequestToken getRequestToken() {
        try {
            return service.getRequestToken();
        } catch (Exception e) {
            throw new RuntimeException("Exception while loading request token", e);
        }
    }

    public OAuth1AccessToken getAccessToken(OAuth1RequestToken token, String verifier) {
        try {
            return service.getAccessToken(token, verifier);
        } catch (Exception e) {
            throw new RuntimeException("Exception while loading access token", e);
        }
    }

    public User getUser(OAuth1AccessToken accessToken) {
        try {
            return oauthUserService.mapToUser(mapToUser(fetchProfile(accessToken)));
        } catch (LoginNotMigratedException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Exception while validating a user", e);
        }
    }

    protected String fetchProfile(OAuth1AccessToken accessToken) throws Exception {
        OAuthRequest request = new OAuthRequest(GET, "https://api.twitter.com/1.1/account/verify_credentials.json");
        service.signRequest(accessToken, request);
        Response response = service.execute(request);
        return response.getBody();
    }

    private TwitterUser mapToUser(String body) throws java.io.IOException {
        return mapper.readValue(body, TwitterUser.class);
    }
}

