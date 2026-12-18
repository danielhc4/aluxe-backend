package com.aluxe.auth.ratelimit;

import java.time.Clock;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RateLimitConfig {

    /** Limita prelogin, login y registro por IP (app.security.rate-limit.*). */
    @Bean
    RateLimiter authRateLimiter(@Value("${app.security.rate-limit.max-attempts}") int maxAttempts,
                                @Value("${app.security.rate-limit.window}") Duration window) {
        return new RateLimiter(maxAttempts, window, Clock.systemUTC());
    }
}
