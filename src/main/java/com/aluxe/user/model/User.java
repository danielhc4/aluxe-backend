package com.aluxe.user.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Usuario de la bóveda. No contiene ningún secreto en claro: ni la contraseña maestra
 * ni la clave de la bóveda (que se guarda cifrada con una clave que solo conoce el cliente).
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Siempre en minúsculas. */
    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(nullable = false, length = 100)
    private String name;

    /** bcrypt de la clave de autenticación derivada en el cliente. */
    @Column(nullable = false, length = 100)
    private String authHash;

    @Column(nullable = false, length = 20)
    private String kdfType;

    @Column(nullable = false)
    private int kdfIterations;

    @Column(nullable = false)
    private int kdfMemoryKib;

    @Column(nullable = false)
    private int kdfParallelism;

    @Column(nullable = false, length = 64)
    private String kdfSalt;

    @Column(nullable = false, length = 1024)
    private String protectedVaultKey;

    @Column(nullable = false)
    private boolean enabled = true;

    /** Se incrementa al cambiar la contraseña maestra; invalida los tokens emitidos antes. */
    @Column(nullable = false)
    private int credentialsVersion;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
