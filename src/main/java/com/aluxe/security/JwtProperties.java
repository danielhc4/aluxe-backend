package com.aluxe.security;

import java.time.Duration;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Configuración de los tokens JWT (prefijo app.security.jwt).
 *
 * @param secret     clave HMAC; mínimo 32 bytes (p. ej. {@code openssl rand -base64 48})
 * @param issuer     emisor que se escribe y se valida en cada token
 * @param expiration validez del access token
 */
@Validated
@ConfigurationProperties("app.security.jwt")
public record JwtProperties(@NotBlank String secret, @NotBlank String issuer, @NotNull Duration expiration) {
}
