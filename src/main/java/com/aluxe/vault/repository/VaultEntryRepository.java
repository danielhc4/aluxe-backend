package com.aluxe.vault.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.aluxe.vault.model.VaultEntry;
import org.springframework.data.jpa.repository.JpaRepository;

/** Todas las consultas filtran por dueño: un usuario nunca puede tocar entradas ajenas. */
public interface VaultEntryRepository extends JpaRepository<VaultEntry, UUID> {

    List<VaultEntry> findAllByOwnerIdOrderByUpdatedAtDesc(Long ownerId);

    Optional<VaultEntry> findByIdAndOwnerId(UUID id, Long ownerId);

    long countByOwnerId(Long ownerId);
}
