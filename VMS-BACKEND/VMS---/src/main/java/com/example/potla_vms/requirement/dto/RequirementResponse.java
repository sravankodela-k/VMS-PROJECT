package com.example.potla_vms.requirement.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.example.potla_vms.common.document.DocumentResponse;

public record RequirementResponse(
        Long id,
        String requirementCode,
        Long clientId,
        String clientName,
        String title,
        String department,
        String jobDescription,
        String responsibilities,
        String educationRequirement,
        String certifications,
        BigDecimal minExperienceYears,
        BigDecimal maxExperienceYears,
        String location,
        String workMode,
        String employmentType,
        BigDecimal minCtc,
        BigDecimal maxCtc,
        String currency,
        int openings,
        int filledOpenings,
        int noticePeriodDays,
        String priority,
        LocalDate targetDate,
        String status,
        String statusReason,
        Integer currentApprovalLevel,
        Integer totalApprovalLevels,
        int approvalCycle,
        boolean eligibleForAllocation,
        Instant submittedAt,
        Long submittedBy,
        Instant approvedAt,
        Long approvedBy,
        Instant closedAt,
        Long closedBy,
        Instant createdAt,
        Instant updatedAt,
        List<RequirementSkillResponse> skills,
        List<RequirementApprovalResponse> approvals,
        List<DocumentResponse> attachments,
        boolean canEdit,
        boolean canSubmit,
        boolean canApproveCurrentLevel,
        boolean canHold,
        boolean canReopen,
        boolean canClose) {
}
