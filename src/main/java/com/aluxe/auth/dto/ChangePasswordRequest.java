package com.aluxe.auth.dto;

import com.aluxe.common.Ciphertext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Cambio de contraseña maestra. Como en el registro, el servidor no recibe ninguna contraseña:
 *
 * @param currentAuthKey        clave de autenticación derivada de la contraseña actual
 * @param newAuthKey            clave de autenticación derivada de la nueva
 * @param newKdf                parámetros (con sal nueva) con los que se derivó la nueva
 * @param newProtectedVaultKey  la misma clave de la bóveda, cifrada con la nueva clave de cifrado
 */
public record ChangePasswordRequest(
        @NotNull @Pattern(regexp = AuthKey.PATTERN, message = AuthKey.MESSAGE) String currentAuthKey,
        @NotNull @Pattern(regexp = AuthKey.PATTERN, message = AuthKey.MESSAGE) String newAuthKey,
        @NotNull @Valid KdfParams newKdf,
        @NotNull @Size(max = 1024) @Pattern(regexp = Ciphertext.PATTERN, message = "formato cifrado no válido")
        String newProtectedVaultKey) {
}
