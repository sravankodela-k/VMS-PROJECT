package com.example.potla_vms.allocation.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.allocation.dto.AllocateRequest;
import com.example.potla_vms.allocation.dto.AllocationResponse;
import com.example.potla_vms.allocation.dto.VendorSuggestionResponse;
import com.example.potla_vms.allocation.service.AllocationService;
import com.example.potla_vms.allocation.service.VendorMatchingService;
import com.example.potla_vms.common.response.ApiResponse;

import jakarta.validation.Valid;

/** Module 5: vendor suggestions and allocation, from the requirement's point of view. */
@RestController
@RequestMapping("/api/requirements/{requirementId}")
public class RequirementAllocationController {

    private final AllocationService allocationService;
    private final VendorMatchingService matchingService;

    public RequirementAllocationController(AllocationService allocationService, VendorMatchingService matchingService) {
        this.allocationService = allocationService;
        this.matchingService = matchingService;
    }

    @GetMapping("/vendor-suggestions")
    public ResponseEntity<ApiResponse<List<VendorSuggestionResponse>>> suggestions(
            @PathVariable Long requirementId, @RequestParam(defaultValue = "false") boolean includeAll) {
        return ResponseEntity.ok(ApiResponse.ok("Vendor suggestions loaded",
                matchingService.suggestForRequirement(requirementId, includeAll)));
    }

    @GetMapping("/allocations")
    public ResponseEntity<ApiResponse<List<AllocationResponse>>> list(@PathVariable Long requirementId) {
        return ResponseEntity.ok(ApiResponse.ok("Allocations loaded", allocationService.listForRequirement(requirementId)));
    }

    @PostMapping("/allocations")
    public ResponseEntity<ApiResponse<List<AllocationResponse>>> allocate(@PathVariable Long requirementId,
                                                                          @Valid @RequestBody AllocateRequest request) {
        List<AllocationResponse> created = allocationService.allocate(requirementId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
                created.size() == 1 ? "Requirement allocated to 1 vendor" : "Requirement allocated to " + created.size() + " vendors",
                created));
    }
}
