package com.example.potla_vms.allocation.dto;

import java.time.LocalDate;

/**
 * Result of checking whether a vendor may submit a candidate against an allocation. Candidate submission (Module 6)
 * must call the service-level check again on the server: this is the same answer, never a substitute for it.
 */
public record SubmissionEligibilityResponse(Long allocationId, Long requirementId, Long vendorId, boolean eligible,
                                            String reasonCode, String message, LocalDate submissionDeadline,
                                            int submissionCap, int submissionsUsed, int remainingSubmissions) {
}
