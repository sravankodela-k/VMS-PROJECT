package com.example.potla_vms.vendor.dto;

import com.example.potla_vms.auth.dto.PasswordRules;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VendorUserCreateRequest(
        @NotBlank(message = "Full name is required") @Size(max = 150, message = "Name is too long") String fullName,
        @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address")
        @Size(max = 190, message = "Email is too long") String email,
        @Pattern(regexp = VendorRules.OPTIONAL_PHONE_REGEX, message = VendorRules.PHONE_MESSAGE) String phone,
        @NotBlank(message = "Initial password is required")
        @Pattern(regexp = PasswordRules.REGEX, message = PasswordRules.MESSAGE) String password,
        boolean vendorAdmin) {
}
