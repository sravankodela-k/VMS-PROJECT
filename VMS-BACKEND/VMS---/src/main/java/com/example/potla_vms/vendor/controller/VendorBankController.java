package com.example.potla_vms.vendor.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.common.response.ApiResponse;
import com.example.potla_vms.vendor.dto.BankDetailsRequest;
import com.example.potla_vms.vendor.dto.BankDetailsResponse;
import com.example.potla_vms.vendor.dto.RevealedBankDetailsResponse;
import com.example.potla_vms.vendor.service.VendorAccessService;
import com.example.potla_vms.vendor.service.VendorBankService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/vendors/{ref}/bank-details")
public class VendorBankController {

    private final VendorAccessService access;
    private final VendorBankService bankService;

    public VendorBankController(VendorAccessService access, VendorBankService bankService) {
        this.access = access;
        this.bankService = bankService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<BankDetailsResponse>> get(@PathVariable String ref) {
        return ResponseEntity.ok(ApiResponse.ok("Bank details loaded (account number masked)", bankService.get(access.forRead(ref))));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<BankDetailsResponse>> save(@PathVariable String ref,
                                                                 @Valid @RequestBody BankDetailsRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Bank details saved", bankService.save(access.forWrite(ref), request)));
    }

    /** Full account number: only for staff with VENDOR_BANK_REVEAL; each call is written to the audit trail. */
    @GetMapping("/reveal")
    @PreAuthorize("hasAuthority('VENDOR_BANK_REVEAL')")
    public ResponseEntity<ApiResponse<RevealedBankDetailsResponse>> reveal(@PathVariable String ref) {
        return ResponseEntity.ok(ApiResponse.ok("Bank details revealed", bankService.reveal(access.requireNumericId(ref))));
    }
}
