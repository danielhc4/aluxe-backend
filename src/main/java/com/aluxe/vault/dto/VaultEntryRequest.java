package com.aluxe.vault.dto;

import com.aluxe.common.Ciphertext;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** @param data entrada cifrada en el cliente (v1.&lt;iv&gt;.&lt;ciphertext&gt;) */
public record VaultEntryRequest(
        @NotBlank @Size(max = 100_000) @Pattern(regexp = Ciphertext.PATTERN, message = "formato cifrado no válido")
        String data) {
}
