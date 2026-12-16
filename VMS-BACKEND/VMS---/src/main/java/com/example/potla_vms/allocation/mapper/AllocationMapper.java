package com.example.potla_vms.allocation.mapper;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

import com.example.potla_vms.allocation.dto.AllocationHistoryResponse;
import com.example.potla_vms.allocation.dto.AllocationResponse;
import com.example.potla_vms.allocation.dto.AllocationRuleResponse;
import com.example.potla_vms.allocation.dto.SubmissionEligibilityResponse;
import com.example.potla_vms.allocation.dto.VendorAllocationResponse;
import com.example.potla_vms.allocation.entity.Allocation;
import com.example.potla_vms.allocation.entity.AllocationHistory;
import com.example.potla_vms.allocation.entity.AllocationRule;
import com.example.potla_vms.allocation.entity.AllocationStatus;
import com.example.potla_vms.requirement.entity.Requirement;

public final class AllocationMapper {

    private AllocationMapper() {
    }

    /**
     * @param reallocatedToId the allocation this one was reassigned to, if any
     * @param forClient       true for client users: internal fields (match score, notes, reasons) are left out
     */
    public static AllocationResponse toResponse(Allocation a, Long reallocatedToId, boolean forClient, Instant now,
                                                LocalDate today, int dueSoonDays) {
        Requirement req = a.getRequirement();
        AllocationStatus status = a.getStatus();
        boolean live = status.isLive();
        boolean responseOverdue = status == AllocationStatus.PENDING && now.isAfter(a.getResponseDeadline());
        return new AllocationResponse(
                a.getId(),
                req.getId(), req.getRequirementCode(), req.getTitle(),
                req.getClient().getId(), req.getClient().getCompanyName(),
                a.getVendor().getId(), a.getVendor().getAgencyName(),
                a.getVendor().getTier() == null ? null : a.getVendor().getTier().name(),
                status.name(),
                a.getSubmissionDeadline(),
                deadlineState(a, today, dueSoonDays),
                a.getResponseDeadline(), responseOverdue,
                a.getSlaHours(), a.getSlaDueAt(), a.getSlaBreachedAt(), slaStatus(a, now),
                a.getSubmissionCap(), a.getSubmissionsCount(),
                Math.max(a.getSubmissionCap() - a.getSubmissionsCount(), 0),
                forClient ? null : a.getMatchScore(),
                forClient ? null : a.getNotes(),
                a.getAllocatedAt(), forClient ? null : a.getAllocatedBy(),
                a.getRespondedAt(),
                forClient ? null : a.getDeclineReason(),
                forClient ? null : a.getStatusReason(),
                a.getStatusChangedAt(),
                a.getReallocatedFromId(), reallocatedToId,
                a.getReallocationDepth(),
                status.isReassignable() && reallocatedToId == null && !forClient);
    }

    public static VendorAllocationResponse toVendorContract(Allocation a, SubmissionEligibilityResponse eligibility) {
        Requirement req = a.getRequirement();
        return new VendorAllocationResponse(a.getId(), req.getId(), a.getVendor().getId(), a.getStatus().name(),
                a.getSubmissionDeadline(), req.getRequirementCode(), req.getTitle(), a.getSubmissionCap(),
                a.getSubmissionsCount(), Math.max(a.getSubmissionCap() - a.getSubmissionsCount(), 0),
                a.getResponseDeadline(), a.getSlaDueAt(), eligibility.eligible(), eligibility.reasonCode());
    }

    public static AllocationHistoryResponse toHistory(AllocationHistory h) {
        return new AllocationHistoryResponse(h.getId(), h.getAction(), h.getOldStatus(), h.getNewStatus(),
                h.getComments(), h.getPerformedByName(), h.getPerformedByEmail(), h.getCreatedAt());
    }

    public static AllocationRuleResponse toRule(AllocationRule r) {
        return new AllocationRuleResponse(r.getId(), r.getRuleName(), r.getSkillWeight(), r.getLocationWeight(),
                r.getTierWeight(), r.getPerformanceWeight(), r.getMinMatchScore(),
                r.getMinTier() == null ? null : r.getMinTier().name(), r.getMinPerformanceScore(),
                r.isRequireSkillOverlap(), r.getDefaultResponseHours(), r.getDefaultSlaHours(),
                r.getDefaultSubmissionCap(), r.getMaxVendorsPerRequirement(), r.getReallocationPolicy().name(),
                r.getMaxAutoReallocations(), r.getUpdatedAt());
    }

    static String deadlineState(Allocation a, LocalDate today, int dueSoonDays) {
        if (!a.getStatus().isLive()) {
            return "NOT_APPLICABLE";
        }
        if (today.isAfter(a.getSubmissionDeadline())) {
            return "OVERDUE";
        }
        return !today.plusDays(dueSoonDays).isBefore(a.getSubmissionDeadline()) ? "DUE_SOON" : "ON_TRACK";
    }

    /** The first-submission SLA runs from acceptance; a submission before the due time meets it. */
    static String slaStatus(Allocation a, Instant now) {
        if (a.getSlaBreachedAt() != null) {
            return "BREACHED";
        }
        switch (a.getStatus()) {
            case PENDING:
                return "NOT_STARTED";
            case ACCEPTED:
                if (a.getSubmissionsCount() > 0) {
                    return "MET";
                }
                if (a.getSlaDueAt() == null) {
                    return "NOT_STARTED";
                }
                if (now.isAfter(a.getSlaDueAt())) {
                    return "BREACHED";
                }
                Duration window = Duration.ofHours(a.getSlaHours());
                Duration left = Duration.between(now, a.getSlaDueAt());
                return left.compareTo(window.dividedBy(4)) <= 0 ? "AT_RISK" : "ON_TRACK";
            default:
                return "NOT_APPLICABLE";
        }
    }
}
