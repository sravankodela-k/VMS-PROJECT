package com.vms.allocation;

import com.vms.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/allocations")
public class AllocationController {

    private final AllocationService allocationService;

    public AllocationController(AllocationService allocationService) {
        this.allocationService = allocationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Allocation>>> getAllAllocations(
            @RequestParam(required = false) Long vendorId,
            @RequestParam(required = false) Long requirementId) {
        if (vendorId != null) {
            return ResponseEntity.ok(ApiResponse.success(allocationService.getAllocationsByVendor(vendorId)));
        }
        if (requirementId != null) {
            return ResponseEntity.ok(ApiResponse.success(allocationService.getAllocationsByRequirement(requirementId)));
        }
        return ResponseEntity.ok(ApiResponse.success(allocationService.getAllAllocations()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Allocation>> createAllocation(@RequestBody Allocation allocation, Authentication auth) {
        String user = auth != null ? auth.getName() : "Admin";
        Allocation created = allocationService.createAllocation(allocation, user);
        return ResponseEntity.ok(ApiResponse.success("Requirement allocated successfully", created));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<Allocation>> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            Authentication auth) {
        AllocationStatus status = AllocationStatus.valueOf(body.get("status").toUpperCase());
        String reason = body.get("reason");
        String user = auth != null ? auth.getName() : "Vendor";
        Allocation updated = allocationService.updateStatus(id, status, reason, user);
        return ResponseEntity.ok(ApiResponse.success("Allocation status updated", updated));
    }
}
