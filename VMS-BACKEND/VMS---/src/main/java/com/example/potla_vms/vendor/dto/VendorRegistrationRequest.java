package com.example.potla_vms.vendor.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record VendorRegistrationRequest(
        @Valid @NotNull(message = "Agency details are required") VendorProfileRequest agency,
        @Valid @NotNull(message = "Account details are required") VendorAdminRequest admin,
        @Valid BankDetailsRequest bank) {
}
