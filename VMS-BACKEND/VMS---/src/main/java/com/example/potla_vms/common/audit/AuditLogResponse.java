package com.example.potla_vms.common.audit;

import java.time.Instant;

public record AuditLogResponse(Long id, String action, String oldValue, String newValue, String reason,
                               String performedBy, Instant createdAt) {
}
