package com.example.potla_vms.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RoleUpdateRequest(
        @NotBlank(message = "Display name is required") @Size(max = 100, message = "Display name is too long") String displayName,
        @Size(max = 255, message = "Description is too long") String description) {
}
