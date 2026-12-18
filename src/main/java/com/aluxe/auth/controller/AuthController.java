package com.aluxe.auth.controller;

import com.aluxe.auth.dto.ChangePasswordRequest;
import com.aluxe.auth.dto.KdfParams;
import com.aluxe.auth.dto.LoginRequest;
import com.aluxe.auth.dto.PreloginRequest;
import com.aluxe.auth.dto.RegisterRequest;
import com.aluxe.auth.dto.SessionResponse;
import com.aluxe.auth.dto.TokenResponse;
import com.aluxe.auth.dto.UserResponse;
import com.aluxe.auth.ratelimit.RateLimiter;
import com.aluxe.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final RateLimiter authRateLimiter;

    /** Paso previo al login: parámetros para derivar las claves de la contraseña maestra. */
    @PostMapping("/prelogin")
    public KdfParams prelogin(@Valid @RequestBody PreloginRequest request, HttpServletRequest http) {
        authRateLimiter.check("prelogin:" + http.getRemoteAddr());
        return authService.prelogin(request.email());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse register(@Valid @RequestBody RegisterRequest request, HttpServletRequest http) {
        authRateLimiter.check("register:" + http.getRemoteAddr());
        return authService.register(request);
    }

    @PostMapping("/login")
    public SessionResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        authRateLimiter.check("login:" + http.getRemoteAddr());
        return authService.login(request);
    }

    /** Renueva el token mientras la sesión siga activa en el cliente. */
    @PostMapping("/refresh")
    public TokenResponse refresh(@AuthenticationPrincipal Jwt jwt) {
        return authService.refresh(Long.valueOf(jwt.getSubject()));
    }

    /** Cambia la contraseña maestra y cierra las demás sesiones. Devuelve el token nuevo de esta. */
    @PostMapping("/change-password")
    public TokenResponse changePassword(@AuthenticationPrincipal Jwt jwt,
                                        @Valid @RequestBody ChangePasswordRequest request) {
        authRateLimiter.check("change-password:" + jwt.getSubject());
        return authService.changeMasterPassword(Long.valueOf(jwt.getSubject()), request);
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return authService.me(Long.valueOf(jwt.getSubject()));
    }
}
