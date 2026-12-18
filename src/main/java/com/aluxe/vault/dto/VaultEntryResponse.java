package com.aluxe.vault.dto;

import java.time.Instant;
import java.util.UUID;

import com.aluxe.vault.model.VaultEntry;

public record VaultEntryResponse(UUID id, String data, Instant createdAt, Instant updatedAt) {

    public static VaultEntryResponse from(VaultEntry entry) {
        return new VaultEntryResponse(entry.getId(), entry.getData(), entry.getCreatedAt(), entry.getUpdatedAt());
    }
}
