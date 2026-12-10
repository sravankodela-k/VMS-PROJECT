package com.example.potla_vms.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(
        @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address")
        @Size(max = 190, message = "Email is too long") String email,
        @NotBlank(message = "Full name is required") @Size(max = 150, message = "Full name is too long") String fullName,
        @Pattern(regexp = "^$|^\\+?[0-9\\-\\s]{7,20}$", message = "Enter a valid phone number") String phone,
        @NotNull(message = "Role is required") Long roleId,
        @NotBlank(message = "Initial password is required")
        @Pattern(regexp = PasswordRules.REGEX, message = PasswordRules.MESSAGE) String password) {
}
