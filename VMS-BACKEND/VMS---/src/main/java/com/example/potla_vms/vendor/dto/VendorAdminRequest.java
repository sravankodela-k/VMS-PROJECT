package com.example.potla_vms.vendor.dto;

import com.example.potla_vms.auth.dto.PasswordRules;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** The person registering the agency: becomes the agency administrator (a vendor user). */
public record VendorAdminRequest(
        @NotBlank(message = "Your full name is required") @Size(max = 150, message = "Name is too long") String fullName,
        @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address")
        @Size(max = 190, message = "Email is too long") String email,
        @NotBlank(message = "Phone is required")
        @Pattern(regexp = VendorRules.PHONE_REGEX, message = VendorRules.PHONE_MESSAGE) String phone,
        @NotBlank(message = "Password is required")
        @Pattern(regexp = PasswordRules.REGEX, message = PasswordRules.MESSAGE) String password) {
}
