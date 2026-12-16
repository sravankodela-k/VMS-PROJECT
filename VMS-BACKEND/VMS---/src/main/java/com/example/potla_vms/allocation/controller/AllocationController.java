package com.example.potla_vms.allocation.controller;

import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.allocation.dto.AllocationDeclineRequest;
import com.example.potla_vms.allocation.dto.AllocationHistoryResponse;
import com.example.potla_vms.allocation.dto.AllocationResponse;
import com.example.potla_vms.allocation.dto.AllocationRevokeRequest;
import com.example.potla_vms.allocation.dto.AllocationStatsResponse;
import com.example.potla_vms.allocation.dto.AllocationTermsRequest;
import com.example.potla_vms.allocation.dto.ReallocateRequest;
import com.example.potla_vms.allocation.dto.SubmissionEligibilityResponse;
import com.example.potla_vms.allocation.dto.VendorAllocationResponse;
import com.example.potla_vms.allocation.service.AllocationService;
import com.example.potla_vms.common.response.ApiResponse;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.common.util.PageRequestFactory;

import jakarta.validation.Valid;

/** Module 5: allocations, vendor responses, reallocation, SLA / deadline tracking and the submission contract. */
@RestController
@RequestMapping("/api/allocations")
public class AllocationController {

    private static final Set<String> SORT_FIELDS = Set.of(
            "id", "status", "submissionDeadline", "responseDeadline", "allocatedAt", "statusChangedAt",
            "submissionCap", "submissionsCount", "createdAt", "updatedAt");

    private final AllocationService allocationService;

    public AllocationController(AllocationService allocationService) {
        this.allocationService = allocationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<AllocationResponse>>> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long requirementId,
            @RequestParam(required = false) Long vendorId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort) {
        Pageable pageable = PageRequestFactory.of(page, size, sort, SORT_FIELDS,
                Sort.by(Sort.Direction.DESC, "allocatedAt"));
        return ResponseEntity.ok(ApiResponse.ok("Allocations loaded",
                allocationService.search(q, requirementId, vendorId, status, pageable)));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<AllocationStatsResponse>> stats() {
        return ResponseEntity.ok(ApiResponse.ok("Allocation statistics loaded", allocationService.stats()));
    }

    /**
     * Integration contract for candidate submission. {@code vendorRef} is a vendor id or "me"; a vendor user can
     * only read their own agency, staff need ALLOCATION_VIEW.
     */
    @GetMapping("/vendor/{vendorRef}")
    public ResponseEntity<ApiResponse<List<VendorAllocationResponse>>> forVendor(
            @PathVariable String vendorRef, @RequestParam(required = false) String status) {
        return ResponseEntity.ok(ApiResponse.ok("Vendor allocations loaded",
                allocationService.listForVendor(vendorRef, status)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AllocationResponse>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Allocation loaded", allocationService.get(id)));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<ApiResponse<List<AllocationHistoryResponse>>> history(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Allocation history loaded", allocationService.history(id)));
    }

    @GetMapping("/{id}/eligibility")
    public ResponseEntity<ApiResponse<SubmissionEligibilityResponse>> eligibility(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Submission eligibility checked", allocationService.eligibility(id)));
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<ApiResponse<AllocationResponse>> accept(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Allocation accepted", allocationService.accept(id)));
    }

    @PostMapping("/{id}/decline")
    public ResponseEntity<ApiResponse<AllocationResponse>> decline(@PathVariable Long id,
                                                                   @Valid @RequestBody AllocationDeclineRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Allocation declined", allocationService.decline(id, request)));
    }

    @PostMapping("/{id}/revoke")
    public ResponseEntity<ApiResponse<AllocationResponse>> revoke(@PathVariable Long id,
                                                                  @Valid @RequestBody AllocationRevokeRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Allocation revoked", allocationService.revoke(id, request)));
    }

    @PutMapping("/{id}/terms")
    public ResponseEntity<ApiResponse<AllocationResponse>> updateTerms(@PathVariable Long id,
                                                                       @Valid @RequestBody AllocationTermsRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Allocation terms updated", allocationService.updateTerms(id, request)));
    }

    @PostMapping("/{id}/reallocate")
    public ResponseEntity<ApiResponse<AllocationResponse>> reallocate(@PathVariable Long id,
                                                                      @Valid @RequestBody ReallocateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Allocation reassigned", allocationService.reallocate(id, request)));
    }
}
