package com.example.potla_vms.allocation.service;

import com.example.potla_vms.allocation.dto.SubmissionEligibilityResponse;

/**
 * Integration contract for candidate submission (Member 3 / Module 6).
 *
 * <p>The submission endpoint must call {@link #registerSubmission} on the server, inside the same transaction that
 * saves the candidate submission. Checks made in the browser are never sufficient: this service verifies, from the
 * authenticated user id, that the vendor is approved and active, the requirement is allocated to that vendor's
 * agency and accepted, the requirement is still open with openings left, the deadline has not passed and the
 * submission cap is not reached.
 *
 * <p>Failures are {@code BusinessRuleException}s (HTTP 422) carrying the {@code reasonCode} documented on
 * {@link SubmissionEligibilityResponse}, or a {@code ForbiddenOperationException} (HTTP 403,
 * {@code ALLOCATION_NOT_FOUND}) when the requirement is not allocated to the caller's agency.
 */
public interface AllocationSubmissionService {

    /** Non-throwing check for the vendor's screens: {@code eligible} plus the reason when not. */
    SubmissionEligibilityResponse checkEligibility(Long requirementId, Long vendorUserId);

    /** Same check, but throws when the vendor may not submit. Returns the allocation that would be used. */
    SubmissionEligibilityResponse assertCanSubmit(Long requirementId, Long vendorUserId);

    /**
     * Validates and atomically consumes one submission slot of the vendor's accepted allocation. Two concurrent
     * submissions can never exceed the cap. Call it in the transaction that persists the candidate submission.
     */
    SubmissionEligibilityResponse registerSubmission(Long requirementId, Long vendorUserId);

    /** Gives a slot back (a submission that was withdrawn or rejected before it counted). */
    void releaseSubmission(Long allocationId);
}
