package com.example.potla_vms.allocation.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.allocation.dto.AllocationRuleRequest;
import com.example.potla_vms.allocation.dto.AllocationRuleResponse;
import com.example.potla_vms.allocation.dto.VendorCapabilityRequest;
import com.example.potla_vms.allocation.dto.VendorCapabilityResponse;
import com.example.potla_vms.allocation.service.AllocationRuleService;
import com.example.potla_vms.common.response.ApiResponse;

import jakarta.validation.Valid;

/** Module 5: vendor matching rules and the skills / locations each vendor is configured for. */
@RestController
@RequestMapping("/api/allocation-rules")
public class AllocationRuleController {

    private final AllocationRuleService ruleService;

    public AllocationRuleController(AllocationRuleService ruleService) {
        this.ruleService = ruleService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<AllocationRuleResponse>> get() {
        return ResponseEntity.ok(ApiResponse.ok("Allocation rules loaded", ruleService.getRule()));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<AllocationRuleResponse>> update(@Valid @RequestBody AllocationRuleRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Allocation rules saved", ruleService.updateRule(request)));
    }

    @GetMapping("/vendors")
    public ResponseEntity<ApiResponse<List<VendorCapabilityResponse>>> vendors() {
        return ResponseEntity.ok(ApiResponse.ok("Vendor matching profiles loaded", ruleService.listVendorCapabilities()));
    }

    @GetMapping("/vendors/{vendorId}/capabilities")
    public ResponseEntity<ApiResponse<VendorCapabilityResponse>> capabilities(@PathVariable Long vendorId) {
        return ResponseEntity.ok(ApiResponse.ok("Vendor matching profile loaded", ruleService.getCapabilities(vendorId)));
    }

    @PutMapping("/vendors/{vendorId}/capabilities")
    public ResponseEntity<ApiResponse<VendorCapabilityResponse>> updateCapabilities(
            @PathVariable Long vendorId, @Valid @RequestBody VendorCapabilityRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Vendor matching profile saved",
                ruleService.updateCapabilities(vendorId, request)));
    }
}
