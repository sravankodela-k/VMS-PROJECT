package com.example.potla_vms.auth.dto;

import java.util.Set;

import jakarta.validation.constraints.NotNull;

public record AssignPermissionsRequest(@NotNull(message = "permissionIds is required") Set<Long> permissionIds) {
}
