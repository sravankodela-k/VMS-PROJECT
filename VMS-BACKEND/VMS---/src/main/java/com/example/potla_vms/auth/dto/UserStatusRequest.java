package com.example.potla_vms.auth.dto;

import com.example.potla_vms.auth.entity.UserStatus;

import jakarta.validation.constraints.NotNull;

public record UserStatusRequest(@NotNull(message = "Status is required") UserStatus status) {
}
