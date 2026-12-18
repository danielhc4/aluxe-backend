package com.aluxe.auth.dto;

/**
 * Respuesta de login/registro.
 *
 * @param protectedVaultKey clave de la bóveda cifrada: el cliente la descifra con su clave de cifrado
 */
public record SessionResponse(TokenResponse token, UserResponse user, String protectedVaultKey) {
}
