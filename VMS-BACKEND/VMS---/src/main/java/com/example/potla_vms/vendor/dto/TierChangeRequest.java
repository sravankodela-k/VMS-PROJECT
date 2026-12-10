package com.example.potla_vms.vendor.dto;

import com.example.potla_vms.vendor.entity.VendorTier;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TierChangeRequest(
        @NotNull(message = "Choose an empanelment tier") VendorTier tier,
        @NotBlank(message = "A reason is required") @Size(min = 5, max = 500, message = "Reason must be 5-500 characters") String reason) {
}
