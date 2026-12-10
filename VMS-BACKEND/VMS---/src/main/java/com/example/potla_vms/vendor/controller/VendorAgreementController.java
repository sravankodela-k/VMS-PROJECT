package com.example.potla_vms.vendor.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.common.response.ApiResponse;
import com.example.potla_vms.vendor.dto.AgreementRequest;
import com.example.potla_vms.vendor.dto.AgreementResponse;
import com.example.potla_vms.vendor.dto.StatusReasonRequest;
import com.example.potla_vms.vendor.service.VendorAccessService;
import com.example.potla_vms.vendor.service.VendorAgreementService;

import jakarta.validation.Valid;

/** Vendor agreements: viewable by the vendor and staff; created, edited and terminated by staff only. */
@RestController
@RequestMapping("/api/vendors/{ref}/agreements")
public class VendorAgreementController {

    private final VendorAccessService access;
    private final VendorAgreementService agreementService;

    public VendorAgreementController(VendorAccessService access, VendorAgreementService agreementService) {
        this.access = access;
        this.agreementService = agreementService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AgreementResponse>>> list(@PathVariable String ref) {
        return ResponseEntity.ok(ApiResponse.ok("Agreements loaded", agreementService.list(access.forRead(ref))));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('VENDOR_AGREEMENT_MANAGE')")
    public ResponseEntity<ApiResponse<AgreementResponse>> create(@PathVariable String ref,
                                                                 @Valid @RequestBody AgreementRequest request) {
        return ResponseEntity.status(201).body(ApiResponse.ok("Agreement added",
                agreementService.create(access.requireNumericId(ref), request)));
    }

    @PutMapping("/{agreementId}")
    @PreAuthorize("hasAuthority('VENDOR_AGREEMENT_MANAGE')")
    public ResponseEntity<ApiResponse<AgreementResponse>> update(@PathVariable String ref, @PathVariable Long agreementId,
                                                                 @Valid @RequestBody AgreementRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Agreement updated",
                agreementService.update(access.requireNumericId(ref), agreementId, request)));
    }

    @PostMapping("/{agreementId}/terminate")
    @PreAuthorize("hasAuthority('VENDOR_AGREEMENT_MANAGE')")
    public ResponseEntity<ApiResponse<AgreementResponse>> terminate(@PathVariable String ref, @PathVariable Long agreementId,
                                                                    @Valid @RequestBody StatusReasonRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Agreement terminated",
                agreementService.terminate(access.requireNumericId(ref), agreementId, request.reason())));
    }
}
