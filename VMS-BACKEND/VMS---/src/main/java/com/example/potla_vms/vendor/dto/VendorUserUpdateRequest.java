package com.example.potla_vms.vendor.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VendorUserUpdateRequest(
        @NotBlank(message = "Full name is required") @Size(max = 150, message = "Name is too long") String fullName,
        @Pattern(regexp = VendorRules.OPTIONAL_PHONE_REGEX, message = VendorRules.PHONE_MESSAGE) String phone,
        boolean vendorAdmin) {
}
