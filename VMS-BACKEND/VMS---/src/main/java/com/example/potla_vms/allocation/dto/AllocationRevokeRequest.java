package com.example.potla_vms.allocation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AllocationRevokeRequest(
        @NotBlank(message = "A reason is required")
        @Size(min = 3, max = 500, message = "Reason must be 3 to 500 characters") String reason) {
}
