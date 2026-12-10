package com.example.potla_vms.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Email is required") @Size(max = 190, message = "Email is too long") String email,
        @NotBlank(message = "Password is required") @Size(max = 128, message = "Password is too long") String password) {
}
