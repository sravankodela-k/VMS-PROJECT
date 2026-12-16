package com.example.potla_vms.allocation.service;

import java.time.LocalDate;

import com.example.potla_vms.allocation.dto.SubmissionEligibilityResponse;
import com.example.potla_vms.allocation.entity.Allocation;
import com.example.potla_vms.allocation.entity.AllocationStatus;
import com.example.potla_vms.requirement.entity.Requirement;
import com.example.potla_vms.requirement.entity.RequirementStatus;
import com.example.potla_vms.vendor.entity.VendorStatus;

/**
 * The single definition of "may this vendor submit a candidate against this allocation right now?".
 * Used by the allocation screens and, authoritatively, by {@link AllocationSubmissionService}.
 */
public final class SubmissionRules {

    private SubmissionRules() {
    }

    public static SubmissionEligibilityResponse evaluate(Allocation a, LocalDate today) {
        Requirement req = a.getRequirement();
        String code = null;
        String message = null;
        if (a.getVendor().getStatus() != VendorStatus.APPROVED) {
            code = "VENDOR_NOT_ACTIVE";
            message = "Your agency is not active. Only approved and active vendors can submit candidates.";
        } else if (a.getStatus() == AllocationStatus.PENDING) {
            code = "ALLOCATION_NOT_ACCEPTED";
            message = "Accept the allocation before submitting candidates.";
        } else if (a.getStatus() != AllocationStatus.ACCEPTED) {
            code = "ALLOCATION_NOT_ACTIVE";
            message = "This allocation is " + a.getStatus().name() + " and no longer accepts submissions.";
        } else if (req.getStatus() != RequirementStatus.OPEN) {
            code = "REQUIREMENT_NOT_OPEN";
            message = "The requirement is " + req.getStatus().name() + " and is not accepting submissions.";
        } else if (req.getFilledOpenings() >= req.getOpenings()) {
            code = "REQUIREMENT_FILLED";
            message = "All openings of this requirement are filled.";
        } else if (today.isAfter(a.getSubmissionDeadline())) {
            code = "ALLOCATION_DEADLINE_PASSED";
            message = "The submission deadline (" + a.getSubmissionDeadline() + ") has passed.";
        } else if (a.getSubmissionsCount() >= a.getSubmissionCap()) {
            code = "SUBMISSION_CAP_REACHED";
            message = "The submission cap of " + a.getSubmissionCap() + " candidates has been reached.";
        }
        return result(a, code == null, code, message);
    }

    public static SubmissionEligibilityResponse result(Allocation a, boolean eligible, String code, String message) {
        int remaining = Math.max(a.getSubmissionCap() - a.getSubmissionsCount(), 0);
        return new SubmissionEligibilityResponse(a.getId(), a.getRequirement().getId(), a.getVendor().getId(),
                eligible, code, message, a.getSubmissionDeadline(), a.getSubmissionCap(), a.getSubmissionsCount(),
                remaining);
    }
}
