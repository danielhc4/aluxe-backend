package com.aluxe.security;

import java.time.Instant;

import com.aluxe.user.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * Emite access tokens JWT firmados con HS256.
 * Claims: sub = id del usuario, cv = versión de sus credenciales (ver {@link CredentialsVersionValidator}).
 */
@Service
@RequiredArgsConstructor
public class JwtService {

    public static final String CREDENTIALS_VERSION_CLAIM = "cv";

    private final JwtEncoder encoder;
    private final JwtProperties properties;

    public String generateToken(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .issuedAt(now)
                .expiresAt(now.plus(properties.expiration()))
                .subject(user.getId().toString())
                .claim(CREDENTIALS_VERSION_CLAIM, user.getCredentialsVersion())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public long expiresInSeconds() {
        return properties.expiration().toSeconds();
    }
}
