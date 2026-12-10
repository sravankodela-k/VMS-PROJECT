package com.example.potla_vms.requirement.dto;

public record RequirementDashboardStatsResponse(
        long total,
        long draft,
        long pendingApproval,
        long open,
        long onHold,
        long closed,
        long rejected,
        long awaitingMyApproval) {
}
