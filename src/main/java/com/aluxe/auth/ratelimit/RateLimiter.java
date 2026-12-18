package com.aluxe.auth.ratelimit;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limitador en memoria de ventana fija: como mucho maxAttempts por clave y ventana.
 * Suficiente para una sola instancia; con varias instancias habría que moverlo a Redis o similar.
 */
public class RateLimiter {

    private static final int CLEANUP_THRESHOLD = 10_000;

    private final int maxAttempts;
    private final Duration window;
    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public RateLimiter(int maxAttempts, Duration window, Clock clock) {
        this.maxAttempts = maxAttempts;
        this.window = window;
        this.clock = clock;
    }

    /** Registra un intento; lanza TooManyRequestsException si la clave ha superado el límite. */
    public void check(String key) {
        Instant now = clock.instant();
        if (windows.size() > CLEANUP_THRESHOLD) {
            windows.values().removeIf(w -> w.isExpired(now, window));
        }
        Window current = windows.compute(key, (k, w) ->
                w == null || w.isExpired(now, window) ? new Window(now, 1) : new Window(w.start(), w.count() + 1));
        if (current.count() > maxAttempts) {
            throw new TooManyRequestsException(Duration.between(now, current.start().plus(window)));
        }
    }

    private record Window(Instant start, int count) {
        boolean isExpired(Instant now, Duration window) {
            return !now.isBefore(start.plus(window));
        }
    }
}
