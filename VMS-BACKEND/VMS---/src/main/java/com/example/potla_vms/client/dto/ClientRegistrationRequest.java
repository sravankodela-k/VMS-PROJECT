package com.example.potla_vms.client.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record ClientRegistrationRequest(
        @Valid @NotNull(message = "Company details are required") ClientProfileRequest company,
        @Valid @NotNull(message = "Account details are required") ClientAdminRequest admin) {
}
