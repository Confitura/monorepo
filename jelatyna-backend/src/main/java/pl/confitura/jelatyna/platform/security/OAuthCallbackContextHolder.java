package pl.confitura.jelatyna.platform.security;

import static java.util.concurrent.TimeUnit.MINUTES;

import java.util.Map;

import net.jodah.expiringmap.ExpiringMap;

public class OAuthCallbackContextHolder {
    // Far more sign-ins than ever run within 5 minutes; once full, the oldest pending one is dropped so a new one
    // still starts.
    private Map<String, OAuth2Context> tokenToContext = ExpiringMap.builder()
            .expiration(5, MINUTES)
            .maxSize(10_000)
            .build();

    public OAuth2Context getSecretFor(String token) {
        return tokenToContext.get(token);
    }

    public void setContext(String token, String secret, String state) {
        tokenToContext.put(token, new OAuth2Context(secret, state));
    }

    public record OAuth2Context(String secret, String state) {
    }

}
