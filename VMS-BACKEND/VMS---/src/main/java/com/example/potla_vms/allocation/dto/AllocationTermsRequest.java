package com.example.potla_vms.allocation.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Change the deadline, cap or SLA of a live (pending or accepted) allocation. */
public record AllocationTermsRequest(
        @NotNull(message = "Submission deadline is required") LocalDate submissionDeadline,
        @NotNull(message = "Submission cap is required")
        @Min(value = 1, message = "Submission cap must be at least 1")
        @Max(value = 1000, message = "Submission cap cannot exceed 1000") Integer submissionCap,
        @Min(value = 1, message = "SLA must be at least 1 hour")
        @Max(value = 2160, message = "SLA cannot exceed 2160 hours") Integer slaHours,
        @Min(value = 1, message = "Response window must be at least 1 hour")
        @Max(value = 720, message = "Response window cannot exceed 720 hours") Integer extendResponseHours,
        @NotBlank(message = "A reason is required")
        @Size(min = 3, max = 500, message = "Reason must be 3 to 500 characters") String reason) {
}
