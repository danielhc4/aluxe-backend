package com.aluxe.auth.ratelimit;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RateLimiterTest {

    private Instant now = Instant.parse("2026-01-01T00:00:00Z");
    private final Clock clock = new Clock() {
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    };

    @Test
    void blocksAfterMaxAttemptsAndResetsAfterWindow() {
        RateLimiter limiter = new RateLimiter(3, Duration.ofMinutes(5), clock);

        for (int i = 0; i < 3; i++) {
            limiter.check("login:1.2.3.4");
        }
        assertThatThrownBy(() -> limiter.check("login:1.2.3.4"))
                .isInstanceOf(TooManyRequestsException.class);

        // Otra clave no se ve afectada
        assertThatCode(() -> limiter.check("login:5.6.7.8")).doesNotThrowAnyException();

        now = now.plus(Duration.ofMinutes(5));
        assertThatCode(() -> limiter.check("login:1.2.3.4")).doesNotThrowAnyException();
    }
}
