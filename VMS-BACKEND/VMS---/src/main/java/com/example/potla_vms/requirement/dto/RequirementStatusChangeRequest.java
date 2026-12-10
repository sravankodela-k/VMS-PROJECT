package com.example.potla_vms.requirement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RequirementStatusChangeRequest(
        @NotBlank(message = "Please provide a reason") @Size(min = 5, max = 500, message = "Reason must be 5-500 characters") String reason) {
}
