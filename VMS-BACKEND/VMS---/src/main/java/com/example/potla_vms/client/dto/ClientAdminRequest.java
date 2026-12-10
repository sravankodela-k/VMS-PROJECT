package com.example.potla_vms.client.dto;

import com.example.potla_vms.auth.dto.PasswordRules;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** The person registering the company: becomes the company administrator and primary contact. */
public record ClientAdminRequest(
        @NotBlank(message = "Your full name is required") @Size(max = 150, message = "Name is too long") String fullName,
        @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address")
        @Size(max = 190, message = "Email is too long") String email,
        @NotBlank(message = "Phone is required")
        @Pattern(regexp = ClientRules.PHONE_REGEX, message = ClientRules.PHONE_MESSAGE) String phone,
        @Size(max = 100, message = "Designation is too long") String designation,
        @NotBlank(message = "Password is required")
        @Pattern(regexp = PasswordRules.REGEX, message = PasswordRules.MESSAGE) String password) {
}
