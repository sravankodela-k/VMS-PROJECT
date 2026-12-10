package com.example.potla_vms.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PermissionUpdateRequest(
        @Size(max = 255, message = "Description is too long") String description,
        @NotBlank(message = "Module is required") @Size(max = 50, message = "Module is too long") String module) {
}
