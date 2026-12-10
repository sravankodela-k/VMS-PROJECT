package com.example.potla_vms.vendor.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AgreementRequest(
        @NotBlank(message = "Agreement number is required")
        @Pattern(regexp = "^[A-Za-z0-9/\\-_.]{3,50}$", message = "Agreement number must be 3-50 letters, digits or / - _ .") String agreementNumber,
        @NotBlank(message = "Title is required") @Size(max = 200, message = "Title is too long") String title,
        @NotNull(message = "Effective date is required") LocalDate effectiveDate,
        LocalDate expiryDate,
        @Min(value = 0, message = "Cannot be negative") @Max(value = 365, message = "Cannot exceed 365 days") int replacementGuaranteeDays,
        @Size(max = 500, message = "Notes are too long") String notes) {
}
