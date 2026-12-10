package com.example.potla_vms.auth.dto;

import java.time.Instant;

public record LoginHistoryResponse(Long id, Long userId, String email, String eventType, boolean success,
                                   String ipAddress, String device, String details, Instant createdAt) {
}
