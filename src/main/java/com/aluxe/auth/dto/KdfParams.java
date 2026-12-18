package com.aluxe.auth.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Parámetros de Argon2id con los que el cliente deriva sus claves de la contraseña maestra.
 * Los mínimos impiden registrar cuentas con una derivación débil.
 *
 * @param salt 16 bytes aleatorios en base64, generados por el cliente al registrarse
 */
public record KdfParams(
        @NotNull @Pattern(regexp = "argon2id", message = "solo se admite argon2id") String type,
        @Min(3) @Max(20) int iterations,
        @Min(65_536) @Max(1_048_576) int memoryKib,
        @Min(1) @Max(16) int parallelism,
        @NotNull @Pattern(regexp = "^[A-Za-z0-9+/]{22}==$", message = "debe ser 16 bytes en base64") String salt) {

    public static final String ARGON2ID = "argon2id";
}
