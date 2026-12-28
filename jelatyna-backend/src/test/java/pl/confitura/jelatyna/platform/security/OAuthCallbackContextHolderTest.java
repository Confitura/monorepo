package pl.confitura.jelatyna.platform.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class OAuthCallbackContextHolderTest {

    @Test
    void dropsTheOldestPendingSignInOnceItHoldsTenThousand() {
        OAuthCallbackContextHolder holder = new OAuthCallbackContextHolder();
        for (int i = 0; i < 10_000; i++) {
            holder.setContext("token-" + i, "secret", "state");
        }

        holder.setContext("newest-token", "newest-secret", "newest-state");

        assertThat(holder.getSecretFor("token-0")).isNull();
        assertThat(holder.getSecretFor("token-1")).isNotNull();
        assertThat(holder.getSecretFor("newest-token"))
                .isEqualTo(new OAuthCallbackContextHolder.OAuth2Context("newest-secret", "newest-state"));
    }
}
