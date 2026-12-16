package com.example.potla_vms.allocation.service;

import java.util.List;

import org.springframework.data.domain.Pageable;

import com.example.potla_vms.allocation.dto.AllocateRequest;
import com.example.potla_vms.allocation.dto.AllocationDeclineRequest;
import com.example.potla_vms.allocation.dto.AllocationHistoryResponse;
import com.example.potla_vms.allocation.dto.AllocationResponse;
import com.example.potla_vms.allocation.dto.AllocationRevokeRequest;
import com.example.potla_vms.allocation.dto.AllocationStatsResponse;
import com.example.potla_vms.allocation.dto.AllocationTermsRequest;
import com.example.potla_vms.allocation.dto.ReallocateRequest;
import com.example.potla_vms.allocation.dto.SubmissionEligibilityResponse;
import com.example.potla_vms.allocation.dto.VendorAllocationResponse;
import com.example.potla_vms.common.response.PageResponse;

/**
 * Module 5: allocate approved, open requirements to approved vendors; vendors accept or decline; staff track
 * deadlines, caps and SLAs and can revoke or reassign. Authorisation is enforced here, not only in the UI.
 */
public interface AllocationService {

    // ---- queries

    /** Staff (ALLOCATION_VIEW), the vendor's own agency (ALLOCATION_VIEW_OWN) or a client's own requirements. */
    PageResponse<AllocationResponse> search(String query, Long requirementId, Long vendorId, String status,
                                            Pageable pageable);

    AllocationResponse get(Long id);

    /** Staff or the owning client. */
    List<AllocationResponse> listForRequirement(Long requirementId);

    /** The integration contract for candidate submission. {@code vendorRef} is a vendor id or "me". */
    List<VendorAllocationResponse> listForVendor(String vendorRef, String status);

    List<AllocationHistoryResponse> history(Long id);

    AllocationStatsResponse stats();

    SubmissionEligibilityResponse eligibility(Long id);

    // ---- staff actions

    /** ALLOCATION_CREATE. Allocates an open requirement to one or more approved vendors. */
    List<AllocationResponse> allocate(Long requirementId, AllocateRequest request);

    /** ALLOCATION_MANAGE. */
    AllocationResponse revoke(Long id, AllocationRevokeRequest request);

    /** ALLOCATION_MANAGE. Changes deadline, cap, SLA or extends the response window of a live allocation. */
    AllocationResponse updateTerms(Long id, AllocationTermsRequest request);

    /** ALLOCATION_MANAGE. Reassigns a declined, expired or revoked allocation to another vendor. */
    AllocationResponse reallocate(Long id, ReallocateRequest request);

    // ---- vendor actions

    /** ALLOCATION_RESPOND, own agency only. */
    AllocationResponse accept(Long id);

    /** ALLOCATION_RESPOND, own agency only; a reason is mandatory. */
    AllocationResponse decline(Long id, AllocationDeclineRequest request);

    // ---- system operations for the scheduler (no user context; never exposed over HTTP)

    List<Long> findExpirableIds(int limit);

    /** Expires one unanswered allocation and applies the reallocation policy. */
    void expire(Long id);

    List<Long> findSlaBreachIds(int limit);

    /** Records an SLA breach on an accepted allocation that has no submission after the SLA elapsed. */
    void flagSlaBreach(Long id);
}
