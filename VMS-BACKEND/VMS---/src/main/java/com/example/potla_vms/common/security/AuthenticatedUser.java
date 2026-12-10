package com.example.potla_vms.common.security;

/** The principal placed in the SecurityContext for every authenticated request. */
public record AuthenticatedUser(Long userId, String email, String fullName, String role, String sessionId) {
}
