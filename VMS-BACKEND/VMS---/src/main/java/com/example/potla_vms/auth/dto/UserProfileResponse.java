package com.example.potla_vms.auth.dto;

import java.time.Instant;
import java.util.List;

/** The signed-in user's identity, role and permissions (used by the frontend for menus and route guards). */
public record UserProfileResponse(Long id, String email, String fullName, String phone, String role,
                                  String roleDisplayName, List<String> permissions, boolean mustChangePassword,
                                  Instant lastLoginAt, Long clientId, boolean clientAdmin) {
}
