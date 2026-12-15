package pl.confitura.jelatyna.platform.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

class RateLimiterTest {

    private static final Instant HOUR_START = Instant.parse("2026-12-12T10:00:00Z");

    @Test
    void aKeyOverItsBudgetGetsAPermitAgainOnlyInTheNextWindow() {
        Clock clock = mock(Clock.class);
        RateLimiter limiter = new RateLimiter(1, Duration.ofHours(1), clock);

        when(clock.millis()).thenReturn(HOUR_START.toEpochMilli());
        assertThat(limiter.tryAcquire("client")).isTrue();
        when(clock.millis()).thenReturn(HOUR_START.plus(Duration.ofMinutes(59)).toEpochMilli());
        assertThat(limiter.tryAcquire("client")).isFalse();
        assertThat(limiter.tryAcquire("another client")).isTrue();
        when(clock.millis()).thenReturn(HOUR_START.plus(Duration.ofHours(1)).toEpochMilli());
        assertThat(limiter.tryAcquire("client")).isTrue();
    }
}
