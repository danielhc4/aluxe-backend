package com.aluxe.security;

import com.aluxe.user.repository.UserRepository;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Rechaza tokens de cuentas desactivadas o borradas y los emitidos antes del último cambio de
 * contraseña maestra (claim "cv" distinto de la versión actual). Así, cambiar la contraseña cierra
 * al instante las sesiones abiertas en otros dispositivos, aunque los JWT no hayan caducado.
 */
public class CredentialsVersionValidator implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error REVOKED = new OAuth2Error(
            OAuth2ErrorCodes.INVALID_TOKEN, "La sesión ya no es válida", null);

    private final UserRepository users;

    public CredentialsVersionValidator(UserRepository users) {
        this.users = users;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        Object claim = jwt.getClaim(JwtService.CREDENTIALS_VERSION_CLAIM);
        if (!(claim instanceof Number version)) {
            return OAuth2TokenValidatorResult.failure(REVOKED);
        }
        long userId;
        try {
            userId = Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException e) {
            return OAuth2TokenValidatorResult.failure(REVOKED);
        }
        boolean valid = users.findById(userId)
                .filter(u -> u.isEnabled() && u.getCredentialsVersion() == version.intValue())
                .isPresent();
        return valid ? OAuth2TokenValidatorResult.success() : OAuth2TokenValidatorResult.failure(REVOKED);
    }
}
