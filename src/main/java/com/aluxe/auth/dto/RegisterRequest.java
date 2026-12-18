package com.aluxe.auth.dto;

import com.aluxe.common.Ciphertext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Registro zero-knowledge: no incluye la contraseña maestra.
 *
 * @param authKey           clave de autenticación derivada en el cliente (32 bytes en base64)
 * @param kdf               parámetros con los que se derivó
 * @param protectedVaultKey clave de la bóveda cifrada con la clave de cifrado del cliente
 */
public record RegisterRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 100) String name,
        @NotNull @Pattern(regexp = AuthKey.PATTERN, message = AuthKey.MESSAGE) String authKey,
        @NotNull @Valid KdfParams kdf,
        @NotNull @Size(max = 1024) @Pattern(regexp = Ciphertext.PATTERN, message = "formato cifrado no válido")
        String protectedVaultKey) {
}
