package com.example.potla_vms.requirement.dto;

import java.time.Instant;

public record RequirementApprovalResponse(
        Long id,
        int approvalCycle,
        int levelOrder,
        String levelName,
        String approverType,
        Long assignedApproverId,
        String status,
        Long decidedBy,
        String decidedByName,
        String decidedByEmail,
        String comments,
        Instant decidedAt,
        Instant createdAt) {
}
