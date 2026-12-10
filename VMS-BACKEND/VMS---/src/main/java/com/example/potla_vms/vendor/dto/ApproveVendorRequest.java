package com.example.potla_vms.vendor.dto;

import com.example.potla_vms.vendor.entity.VendorTier;

import jakarta.validation.constraints.NotNull;

public record ApproveVendorRequest(@NotNull(message = "Choose an empanelment tier") VendorTier tier) {
}
