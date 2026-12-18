package com.aluxe.auth.dto;

/** Clave de autenticación: 32 bytes en base64 (44 caracteres). */
final class AuthKey {

    static final String PATTERN = "^[A-Za-z0-9+/]{43}=$";
    static final String MESSAGE = "debe ser 32 bytes en base64";

    private AuthKey() {
    }
}
