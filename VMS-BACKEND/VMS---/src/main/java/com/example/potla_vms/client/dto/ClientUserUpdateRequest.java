package com.example.potla_vms.client.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClientUserUpdateRequest(
        @NotBlank(message = "Full name is required") @Size(max = 150, message = "Name is too long") String fullName,
        @Pattern(regexp = ClientRules.OPTIONAL_PHONE_REGEX, message = ClientRules.PHONE_MESSAGE) String phone,
        boolean clientAdmin) {
}
