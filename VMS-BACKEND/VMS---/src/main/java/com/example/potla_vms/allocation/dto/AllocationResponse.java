package com.example.potla_vms.allocation.dto;

import java.time.Instant;
import java.time.LocalDate;

/**
 * A vendor allocation with its derived tracking states. {@code slaStatus} is NOT_STARTED, ON_TRACK, AT_RISK, MET,
 * BREACHED or NOT_APPLICABLE; {@code deadlineState} is ON_TRACK, DUE_SOON, OVERDUE or NOT_APPLICABLE.
 * Client users receive the record without internal fields (match score, notes, decline and status reasons).
 */
public record AllocationResponse(Long id, Long requirementId, String requirementCode, String requirementTitle,
                                 Long clientId, String clientName, Long vendorId, String vendorName,
                                 String vendorTier, String status, LocalDate submissionDeadline,
                                 String deadlineState, Instant responseDeadline, boolean responseOverdue,
                                 int slaHours, Instant slaDueAt, Instant slaBreachedAt, String slaStatus,
                                 int submissionCap, int submissionsCount, int remainingSubmissions,
                                 Integer matchScore, String notes, Instant allocatedAt, Long allocatedBy,
                                 Instant respondedAt, String declineReason, String statusReason,
                                 Instant statusChangedAt, Long reallocatedFromId, Long reallocatedToId,
                                 int reallocationDepth, boolean canReallocate) {
}
