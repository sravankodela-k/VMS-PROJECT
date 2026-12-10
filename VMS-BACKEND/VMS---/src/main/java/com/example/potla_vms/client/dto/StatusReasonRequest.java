package com.example.potla_vms.client.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StatusReasonRequest(
        @NotBlank(message = "A reason is required") @Size(min = 5, max = 500, message = "Reason must be 5-500 characters") String reason) {
}
