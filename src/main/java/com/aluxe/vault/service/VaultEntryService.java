package com.aluxe.vault.service;

import java.util.List;
import java.util.UUID;

import com.aluxe.common.exception.ConflictException;
import com.aluxe.common.exception.ResourceNotFoundException;
import com.aluxe.vault.dto.VaultEntryRequest;
import com.aluxe.vault.dto.VaultEntryResponse;
import com.aluxe.vault.model.VaultEntry;
import com.aluxe.vault.repository.VaultEntryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VaultEntryService {

    private final VaultEntryRepository repository;

    @Value("${app.vault.max-entries}")
    private long maxEntries;

    /** La bóveda completa del usuario: el cliente la descifra, ordena y filtra localmente. */
    public List<VaultEntryResponse> findAll(Long ownerId) {
        return repository.findAllByOwnerIdOrderByUpdatedAtDesc(ownerId).stream()
                .map(VaultEntryResponse::from)
                .toList();
    }

    @Transactional
    public VaultEntryResponse create(Long ownerId, VaultEntryRequest request) {
        if (repository.countByOwnerId(ownerId) >= maxEntries) {
            throw new ConflictException("Has alcanzado el número máximo de entradas (" + maxEntries + ")");
        }
        VaultEntry entry = new VaultEntry();
        entry.setOwnerId(ownerId);
        entry.setData(request.data());
        return VaultEntryResponse.from(repository.save(entry));
    }

    @Transactional
    public VaultEntryResponse update(Long ownerId, UUID id, VaultEntryRequest request) {
        VaultEntry entry = getOwned(ownerId, id);
        entry.setData(request.data());
        return VaultEntryResponse.from(repository.saveAndFlush(entry));
    }

    @Transactional
    public void delete(Long ownerId, UUID id) {
        repository.delete(getOwned(ownerId, id));
    }

    /** Una entrada ajena responde igual que una inexistente (404), sin revelar que existe. */
    private VaultEntry getOwned(Long ownerId, UUID id) {
        return repository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Entrada", id));
    }
}
