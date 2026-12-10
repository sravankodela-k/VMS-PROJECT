package com.example.potla_vms.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PermissionCreateRequest(
        @NotBlank(message = "Permission code is required")
        @Pattern(regexp = "^[A-Z][A-Z0-9_]{2,99}$",
                message = "Code must be 3-100 characters: capital letters, digits and underscores, starting with a letter")
        String code,
        @Size(max = 255, message = "Description is too long") String description,
        @NotBlank(message = "Module is required") @Size(max = 50, message = "Module is too long") String module) {
}
