package com.aluxe.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Size(max = 254) String email,
        @NotNull @Pattern(regexp = AuthKey.PATTERN, message = AuthKey.MESSAGE) String authKey) {
}
