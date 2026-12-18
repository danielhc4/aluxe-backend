package com.aluxe.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.aluxe.auth.dto.ChangePasswordRequest;
import com.aluxe.auth.dto.KdfParams;
import com.aluxe.auth.dto.LoginRequest;
import com.aluxe.auth.dto.RegisterRequest;
import com.aluxe.auth.dto.SessionResponse;
import com.aluxe.auth.dto.TokenResponse;
import com.aluxe.auth.dto.UserResponse;
import com.aluxe.common.exception.ConflictException;
import com.aluxe.common.exception.WrongCredentialsException;
import com.aluxe.security.JwtProperties;
import com.aluxe.security.JwtService;
import com.aluxe.user.model.User;
import com.aluxe.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Autenticación zero-knowledge. El cliente deriva de la contraseña maestra (Argon2id + HKDF):
 * <ul>
 *   <li>una clave de autenticación, que es lo único que recibe el servidor (se guarda su bcrypt), y</li>
 *   <li>una clave de cifrado, que nunca sale del cliente y protege la clave de la bóveda.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    /** Parámetros por defecto: los mismos que usa el cliente al registrarse. */
    static final int DEFAULT_ITERATIONS = 3;
    static final int DEFAULT_MEMORY_KIB = 65_536;
    static final int DEFAULT_PARALLELISM = 4;

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;

    /**
     * Devuelve los parámetros de derivación de un email. Si el email no existe devuelve unos
     * falsos pero estables (sal derivada del email), para no revelar qué cuentas existen.
     */
    @Transactional(readOnly = true)
    public KdfParams prelogin(String rawEmail) {
        String email = normalize(rawEmail);
        return users.findByEmail(email)
                .map(u -> new KdfParams(u.getKdfType(), u.getKdfIterations(), u.getKdfMemoryKib(),
                        u.getKdfParallelism(), u.getKdfSalt()))
                .orElseGet(() -> new KdfParams(KdfParams.ARGON2ID, DEFAULT_ITERATIONS, DEFAULT_MEMORY_KIB,
                        DEFAULT_PARALLELISM, fakeSalt(email)));
    }

    @Transactional
    public SessionResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (users.existsByEmail(email)) {
            throw new ConflictException("Ya existe una cuenta con ese email");
        }
        KdfParams kdf = request.kdf();
        User user = new User();
        user.setEmail(email);
        user.setName(request.name().trim());
        setCredentials(user, request.authKey(), kdf, request.protectedVaultKey());
        return sessionFor(users.save(user));
    }

    /**
     * Cambia la contraseña maestra: guarda la nueva clave de autenticación, los nuevos parámetros
     * y la clave de la bóveda recifrada, e incrementa la versión de credenciales para invalidar
     * todos los tokens anteriores. Devuelve un token nuevo para la sesión actual.
     */
    @Transactional
    public TokenResponse changeMasterPassword(Long userId, ChangePasswordRequest request) {
        User user = users.findById(userId)
                .filter(User::isEnabled)
                .orElseThrow(() -> new BadCredentialsException("Cuenta no disponible"));
        if (!passwordEncoder.matches(request.currentAuthKey(), user.getAuthHash())) {
            throw new WrongCredentialsException("La contraseña maestra actual no es correcta");
        }
        setCredentials(user, request.newAuthKey(), request.newKdf(), request.newProtectedVaultKey());
        user.setCredentialsVersion(user.getCredentialsVersion() + 1);
        return token(users.saveAndFlush(user));
    }

    private void setCredentials(User user, String authKey, KdfParams kdf, String protectedVaultKey) {
        user.setAuthHash(passwordEncoder.encode(authKey));
        user.setKdfType(kdf.type());
        user.setKdfIterations(kdf.iterations());
        user.setKdfMemoryKib(kdf.memoryKib());
        user.setKdfParallelism(kdf.parallelism());
        user.setKdfSalt(kdf.salt());
        user.setProtectedVaultKey(protectedVaultKey);
    }

    /** Lanza BadCredentialsException (→ 401) si el email o la clave de autenticación no son válidos. */
    @Transactional(readOnly = true)
    public SessionResponse login(LoginRequest request) {
        String email = normalize(request.email());
        authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, request.authKey()));
        return sessionFor(users.findByEmail(email).orElseThrow());
    }

    /** Emite un token nuevo para una sesión válida, si la cuenta sigue activa. */
    @Transactional(readOnly = true)
    public TokenResponse refresh(Long userId) {
        User user = users.findById(userId)
                .filter(User::isEnabled)
                .orElseThrow(() -> new BadCredentialsException("Cuenta no disponible"));
        return token(user);
    }

    @Transactional(readOnly = true)
    public UserResponse me(Long userId) {
        return users.findById(userId)
                .map(UserResponse::from)
                .orElseThrow(() -> new BadCredentialsException("Cuenta no disponible"));
    }

    private SessionResponse sessionFor(User user) {
        return new SessionResponse(token(user), UserResponse.from(user), user.getProtectedVaultKey());
    }

    private TokenResponse token(User user) {
        return TokenResponse.bearer(jwtService.generateToken(user), jwtService.expiresInSeconds());
    }

    private String fakeSalt(String email) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(jwtProperties.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(("prelogin-salt:" + email).getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(Arrays.copyOf(digest, 16));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase();
    }
}
