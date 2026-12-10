package com.example.potla_vms.auth.dto;

import java.time.Instant;

public record SessionResponse(String sessionId, String deviceLabel, String ipAddress, Instant createdAt,
                              Instant lastActivityAt, Instant expiresAt, boolean current) {
}
