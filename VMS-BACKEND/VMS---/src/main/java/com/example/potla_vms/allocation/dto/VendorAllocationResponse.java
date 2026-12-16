package com.example.potla_vms.allocation.dto;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Integration contract for candidate submission: GET /api/allocations/vendor/{vendorId}.
 * The first five fields are the agreed contract; the rest are additive.
 */
public record VendorAllocationResponse(Long allocationId, Long requirementId, Long vendorId, String status,
                                       LocalDate submissionDeadline, String requirementCode, String requirementTitle,
                                       int submissionCap, int submissionsCount, int remainingSubmissions,
                                       Instant responseDeadline, Instant slaDueAt, boolean canSubmit,
                                       String submitBlockedReason) {
}
