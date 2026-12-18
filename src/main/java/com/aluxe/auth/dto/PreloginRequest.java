package com.aluxe.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PreloginRequest(@NotBlank @Size(max = 254) String email) {
}
