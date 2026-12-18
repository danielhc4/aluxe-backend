package com.aluxe.user.repository;

import java.util.Optional;

import com.aluxe.user.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

/** Los emails se guardan normalizados en minúsculas: buscar siempre con el email normalizado. */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}
