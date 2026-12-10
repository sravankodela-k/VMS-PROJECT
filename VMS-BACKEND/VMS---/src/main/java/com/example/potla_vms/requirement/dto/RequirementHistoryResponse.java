package com.example.potla_vms.requirement.dto;

import java.time.Instant;

public record RequirementHistoryResponse(
        Long id,
        String action,
        String oldStatus,
        String newStatus,
        String fieldChanges,
        String comments,
        Long performedBy,
        String performedByName,
        String performedByEmail,
        Instant createdAt) {
}
