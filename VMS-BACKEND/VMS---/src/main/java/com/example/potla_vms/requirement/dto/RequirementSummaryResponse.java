package com.example.potla_vms.requirement.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record RequirementSummaryResponse(
        Long id,
        String requirementCode,
        Long clientId,
        String clientName,
        String title,
        String department,
        String location,
        String workMode,
        String employmentType,
        BigDecimal minExperienceYears,
        BigDecimal maxExperienceYears,
        BigDecimal minCtc,
        BigDecimal maxCtc,
        String currency,
        int openings,
        int filledOpenings,
        int noticePeriodDays,
        String priority,
        String status,
        Integer currentApprovalLevel,
        Integer totalApprovalLevels,
        boolean eligibleForAllocation,
        List<String> mandatorySkills,
        Instant submittedAt,
        Instant createdAt) {
}
