package com.aluxe.user;

import com.aluxe.user.model.Role;
import com.aluxe.user.model.User;
import com.aluxe.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Crea un usuario ADMIN al arrancar si se definen ADMIN_EMAIL y ADMIN_PASSWORD
 * y ese email todavía no existe. Si no se definen, no hace nada.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.security.admin.email:}")
    private String email;

    @Value("${app.security.admin.password:}")
    private String password;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            return;
        }
        String normalized = email.trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(normalized)) {
            return;
        }
        User admin = new User();
        admin.setEmail(normalized);
        admin.setName("Administrador");
        admin.setPassword(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);
        users.save(admin);
        log.info("Usuario administrador creado: {}", normalized);
    }
}
