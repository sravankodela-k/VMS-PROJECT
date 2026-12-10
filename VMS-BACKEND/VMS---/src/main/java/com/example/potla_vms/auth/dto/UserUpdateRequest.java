package com.example.potla_vms.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @NotBlank(message = "Full name is required") @Size(max = 150, message = "Full name is too long") String fullName,
        @Pattern(regexp = "^$|^\\+?[0-9\\-\\s]{7,20}$", message = "Enter a valid phone number") String phone,
        Long roleId) {
}
