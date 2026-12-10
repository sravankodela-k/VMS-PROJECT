package com.example.potla_vms.vendor.controller;

import java.util.Set;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.common.response.ApiResponse;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.common.util.PageRequestFactory;
import com.example.potla_vms.vendor.dto.ApproveVendorRequest;
import com.example.potla_vms.vendor.dto.StatusReasonRequest;
import com.example.potla_vms.vendor.dto.TierChangeRequest;
import com.example.potla_vms.vendor.dto.VendorDirectoryResponse;
import com.example.potla_vms.vendor.dto.VendorResponse;
import com.example.potla_vms.vendor.dto.VendorSummaryResponse;
import com.example.potla_vms.vendor.service.VendorService;

import jakarta.validation.Valid;

/** VMS staff: list vendors and decide on them; clients: browse approved vendors. */
@RestController
@RequestMapping("/api/vendors")
public class VendorAdminController {

    private static final Set<String> SORT_FIELDS = Set.of("id", "agencyName", "status", "tier", "submittedAt", "createdAt");
    private static final Set<String> DIRECTORY_SORT_FIELDS = Set.of("agencyName", "tier", "city");

    private final VendorService vendorService;

    public VendorAdminController(VendorService vendorService) {
        this.vendorService = vendorService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('VENDOR_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<VendorSummaryResponse>>> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String tier,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort) {
        Pageable pageable = PageRequestFactory.of(page, size, sort, SORT_FIELDS, Sort.by(Sort.Direction.DESC, "submittedAt"));
        return ResponseEntity.ok(ApiResponse.ok("Vendors loaded", vendorService.search(q, status, tier, pageable)));
    }

    /** Approved vendors with public fields only: available to client users and to staff. */
    @GetMapping("/approved")
    @PreAuthorize("hasRole('CLIENT') or hasAuthority('VENDOR_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<VendorDirectoryResponse>>> approved(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort) {
        Pageable pageable = PageRequestFactory.of(page, size, sort, DIRECTORY_SORT_FIELDS, Sort.by(Sort.Direction.ASC, "agencyName"));
        return ResponseEntity.ok(ApiResponse.ok("Approved vendors loaded", vendorService.approvedDirectory(q, pageable)));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('VENDOR_REVIEW')")
    public ResponseEntity<ApiResponse<VendorResponse>> approve(@PathVariable Long id,
                                                               @Valid @RequestBody ApproveVendorRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Vendor approved", vendorService.approve(id, request.tier())));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('VENDOR_REVIEW')")
    public ResponseEntity<ApiResponse<VendorResponse>> reject(@PathVariable Long id,
                                                              @Valid @RequestBody StatusReasonRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Vendor rejected", vendorService.reject(id, request.reason())));
    }

    @PostMapping("/{id}/suspend")
    @PreAuthorize("hasAuthority('VENDOR_STATUS')")
    public ResponseEntity<ApiResponse<VendorResponse>> suspend(@PathVariable Long id,
                                                               @Valid @RequestBody StatusReasonRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Vendor suspended", vendorService.suspend(id, request.reason())));
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('VENDOR_STATUS')")
    public ResponseEntity<ApiResponse<VendorResponse>> activate(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Vendor reactivated", vendorService.activate(id)));
    }

    @PostMapping("/{id}/blacklist")
    @PreAuthorize("hasAuthority('VENDOR_STATUS')")
    public ResponseEntity<ApiResponse<VendorResponse>> blacklist(@PathVariable Long id,
                                                                 @Valid @RequestBody StatusReasonRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Vendor blacklisted", vendorService.blacklist(id, request.reason())));
    }

    @PostMapping("/{id}/lift-blacklist")
    @PreAuthorize("hasAuthority('VENDOR_STATUS')")
    public ResponseEntity<ApiResponse<VendorResponse>> liftBlacklist(@PathVariable Long id,
                                                                     @Valid @RequestBody StatusReasonRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Blacklist lifted", vendorService.liftBlacklist(id, request.reason())));
    }

    @PostMapping("/{id}/tier")
    @PreAuthorize("hasAuthority('VENDOR_STATUS')")
    public ResponseEntity<ApiResponse<VendorResponse>> changeTier(@PathVariable Long id,
                                                                  @Valid @RequestBody TierChangeRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Tier changed", vendorService.changeTier(id, request.tier(), request.reason())));
    }
}
