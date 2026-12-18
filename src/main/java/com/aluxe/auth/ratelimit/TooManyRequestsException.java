package com.aluxe.auth.ratelimit;

import java.time.Duration;

import lombok.Getter;

@Getter
public class TooManyRequestsException extends RuntimeException {

    private final Duration retryAfter;

    public TooManyRequestsException(Duration retryAfter) {
        super("Demasiados intentos. Vuelve a intentarlo más tarde.");
        this.retryAfter = retryAfter;
    }
}
