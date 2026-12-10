package com.example.potla_vms.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RoleCreateRequest(
        @NotBlank(message = "Role name is required")
        @Pattern(regexp = "^[A-Z][A-Z0-9_]{2,49}$",
                message = "Role name must be 3-50 characters: capital letters, digits and underscores, starting with a letter")
        String name,
        @NotBlank(message = "Display name is required") @Size(max = 100, message = "Display name is too long") String displayName,
        @Size(max = 255, message = "Description is too long") String description) {
}
