package com.example.potla_vms.vendor.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.common.audit.AuditLogResponse;
import com.example.potla_vms.common.response.ApiResponse;
import com.example.potla_vms.vendor.dto.VendorProfileRequest;
import com.example.potla_vms.vendor.dto.VendorResponse;
import com.example.potla_vms.vendor.service.VendorAccessService;
import com.example.potla_vms.vendor.service.VendorService;

import jakarta.validation.Valid;

/** Agency profile and status history. {ref} is a vendor id (VMS staff) or "me" (a user of that agency). */
@RestController
@RequestMapping("/api/vendors/{ref}")
public class VendorProfileController {

    private final VendorAccessService access;
    private final VendorService vendorService;

    public VendorProfileController(VendorAccessService access, VendorService vendorService) {
        this.access = access;
        this.vendorService = vendorService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<VendorResponse>> get(@PathVariable String ref) {
        return ResponseEntity.ok(ApiResponse.ok("Vendor loaded", vendorService.get(access.forRead(ref))));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<VendorResponse>> update(@PathVariable String ref,
                                                              @Valid @RequestBody VendorProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Agency profile updated",
                vendorService.updateProfile(access.forWrite(ref), request)));
    }

    @PostMapping("/resubmit")
    public ResponseEntity<ApiResponse<VendorResponse>> resubmit(@PathVariable String ref) {
        return ResponseEntity.ok(ApiResponse.ok("Resubmitted for review", vendorService.resubmit(access.forWrite(ref))));
    }

    @GetMapping("/status-history")
    public ResponseEntity<ApiResponse<List<AuditLogResponse>>> statusHistory(@PathVariable String ref) {
        return ResponseEntity.ok(ApiResponse.ok("Status history loaded", vendorService.statusHistory(access.forRead(ref))));
    }
}
