package com.aluxe.auth.service;

import com.aluxe.auth.dto.LoginRequest;
import com.aluxe.auth.dto.RegisterRequest;
import com.aluxe.auth.dto.TokenResponse;
import com.aluxe.auth.dto.UserResponse;
import com.aluxe.common.exception.ConflictException;
import com.aluxe.common.exception.ResourceNotFoundException;
import com.aluxe.security.JwtService;
import com.aluxe.user.model.User;
import com.aluxe.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Ya existe un usuario con ese email");
        }
        User user = new User();
        user.setEmail(email);
        user.setName(request.name().trim());
        user.setPassword(passwordEncoder.encode(request.password()));
        return tokenFor(users.save(user));
    }

    /** Lanza BadCredentialsException (→ 401) si el email o la contraseña no son válidos. */
    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        String email = normalize(request.email());
        authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));
        return tokenFor(users.findByEmailIgnoreCase(email).orElseThrow());
    }

    @Transactional(readOnly = true)
    public UserResponse me(Long userId) {
        return users.findById(userId)
                .map(UserResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", userId));
    }

    private TokenResponse tokenFor(User user) {
        return TokenResponse.bearer(jwtService.generateToken(user), jwtService.expiresInSeconds(),
                UserResponse.from(user));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase();
    }
}
