package com.example.potla_vms.allocation.dto;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Allocate one requirement to one or more vendors. Blank response / SLA / cap values fall back to the active
 * matching rule's defaults.
 */
public record AllocateRequest(
        @NotEmpty(message = "Select at least one vendor") @Size(max = 20, message = "At most 20 vendors per request")
        List<Long> vendorIds,
        @NotNull(message = "Submission deadline is required") LocalDate submissionDeadline,
        @Min(value = 1, message = "Response window must be at least 1 hour")
        @Max(value = 720, message = "Response window cannot exceed 720 hours") Integer responseHours,
        @Min(value = 1, message = "SLA must be at least 1 hour")
        @Max(value = 2160, message = "SLA cannot exceed 2160 hours") Integer slaHours,
        @Min(value = 1, message = "Submission cap must be at least 1")
        @Max(value = 1000, message = "Submission cap cannot exceed 1000") Integer submissionCap,
        @Size(max = 1000, message = "Notes can be at most 1000 characters") String notes) {
}
