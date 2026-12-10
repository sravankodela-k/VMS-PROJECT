package com.example.potla_vms.requirement.mapper;

import java.util.List;

import com.example.potla_vms.common.document.DocumentResponse;
import com.example.potla_vms.requirement.dto.RequirementApprovalResponse;
import com.example.potla_vms.requirement.dto.RequirementHistoryResponse;
import com.example.potla_vms.requirement.dto.RequirementResponse;
import com.example.potla_vms.requirement.dto.RequirementSkillResponse;
import com.example.potla_vms.requirement.dto.RequirementSummaryResponse;
import com.example.potla_vms.requirement.entity.Requirement;
import com.example.potla_vms.requirement.entity.RequirementApproval;
import com.example.potla_vms.requirement.entity.RequirementHistory;
import com.example.potla_vms.requirement.entity.RequirementSkill;
import com.example.potla_vms.requirement.entity.RequirementStatus;
import com.example.potla_vms.requirement.entity.SkillType;

public final class RequirementMapper {

    private RequirementMapper() {
    }

    public static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static RequirementSkillResponse toSkill(RequirementSkill s) {
        return new RequirementSkillResponse(
                s.getId(),
                s.getSkillName(),
                s.getSkillType().name(),
                s.getMinYears(),
                s.getProficiencyLevel() == null ? null : s.getProficiencyLevel().name());
    }

    public static RequirementApprovalResponse toApproval(RequirementApproval a) {
        return new RequirementApprovalResponse(
                a.getId(),
                a.getApprovalCycle(),
                a.getLevelOrder(),
                a.getLevelName(),
                a.getApproverType().name(),
                a.getAssignedApproverId(),
                a.getStatus().name(),
                a.getDecidedBy(),
                a.getDecidedByName(),
                a.getDecidedByEmail(),
                a.getComments(),
                a.getDecidedAt(),
                a.getCreatedAt());
    }

    public static RequirementHistoryResponse toHistory(RequirementHistory h) {
        return new RequirementHistoryResponse(
                h.getId(),
                h.getAction(),
                h.getOldStatus(),
                h.getNewStatus(),
                h.getFieldChanges(),
                h.getComments(),
                h.getPerformedBy(),
                h.getPerformedByName(),
                h.getPerformedByEmail(),
                h.getCreatedAt());
    }

    public static RequirementSummaryResponse toSummary(Requirement r, List<RequirementSkill> skills) {
        List<String> mandatory = skills.stream()
                .filter(s -> s.getSkillType() == SkillType.MANDATORY)
                .map(RequirementSkill::getSkillName)
                .toList();
        return new RequirementSummaryResponse(
                r.getId(),
                r.getRequirementCode(),
                r.getClient().getId(),
                r.getClient().getCompanyName(),
                r.getTitle(),
                r.getDepartment(),
                r.getLocation(),
                r.getWorkMode().name(),
                r.getEmploymentType().name(),
                r.getMinExperienceYears(),
                r.getMaxExperienceYears(),
                r.getMinCtc(),
                r.getMaxCtc(),
                r.getCurrency(),
                r.getOpenings(),
                r.getFilledOpenings(),
                r.getNoticePeriodDays(),
                r.getPriority().name(),
                r.getStatus().name(),
                r.getCurrentApprovalLevel(),
                r.getTotalApprovalLevels(),
                r.getStatus() == RequirementStatus.OPEN,
                mandatory,
                r.getSubmittedAt(),
                r.getCreatedAt());
    }

    public static RequirementResponse toDetail(Requirement r,
                                               List<RequirementSkill> skills,
                                               List<RequirementApproval> approvals,
                                               List<DocumentResponse> attachments,
                                               boolean canEdit,
                                               boolean canSubmit,
                                               boolean canApproveCurrentLevel,
                                               boolean canHold,
                                               boolean canReopen,
                                               boolean canClose) {
        return new RequirementResponse(
                r.getId(),
                r.getRequirementCode(),
                r.getClient().getId(),
                r.getClient().getCompanyName(),
                r.getTitle(),
                r.getDepartment(),
                r.getJobDescription(),
                r.getResponsibilities(),
                r.getEducationRequirement(),
                r.getCertifications(),
                r.getMinExperienceYears(),
                r.getMaxExperienceYears(),
                r.getLocation(),
                r.getWorkMode().name(),
                r.getEmploymentType().name(),
                r.getMinCtc(),
                r.getMaxCtc(),
                r.getCurrency(),
                r.getOpenings(),
                r.getFilledOpenings(),
                r.getNoticePeriodDays(),
                r.getPriority().name(),
                r.getTargetDate(),
                r.getStatus().name(),
                r.getStatusReason(),
                r.getCurrentApprovalLevel(),
                r.getTotalApprovalLevels(),
                r.getApprovalCycle(),
                r.getStatus() == RequirementStatus.OPEN,
                r.getSubmittedAt(),
                r.getSubmittedBy(),
                r.getApprovedAt(),
                r.getApprovedBy(),
                r.getClosedAt(),
                r.getClosedBy(),
                r.getCreatedAt(),
                r.getUpdatedAt(),
                skills.stream().map(RequirementMapper::toSkill).toList(),
                approvals.stream().map(RequirementMapper::toApproval).toList(),
                attachments,
                canEdit,
                canSubmit,
                canApproveCurrentLevel,
                canHold,
                canReopen,
                canClose);
    }
}
