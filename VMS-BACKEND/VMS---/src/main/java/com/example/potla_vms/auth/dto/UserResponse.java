package com.example.potla_vms.auth.dto;

import java.time.Instant;

public record UserResponse(Long id, String email, String fullName, String phone, Long roleId, String roleName,
                           String roleDisplayName, String status, boolean locked, Instant lockedUntil,
                           boolean mustChangePassword, Instant lastLoginAt, Instant createdAt, Instant updatedAt, Long clientId,
                           boolean clientAdmin) {
}
