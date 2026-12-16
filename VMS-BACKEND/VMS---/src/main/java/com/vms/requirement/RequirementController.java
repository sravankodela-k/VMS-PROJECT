package com.vms.requirement;

import com.vms.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/requirements")
public class RequirementController {

    private final RequirementService requirementService;

    public RequirementController(RequirementService requirementService) {
        this.requirementService = requirementService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Requirement>>> getAllRequirements(@RequestParam(required = false) Long clientId) {
        if (clientId != null) {
            return ResponseEntity.ok(ApiResponse.success(requirementService.getRequirementsByClientId(clientId)));
        }
        return ResponseEntity.ok(ApiResponse.success(requirementService.getAllRequirements()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Requirement>> getRequirementById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(requirementService.getRequirementById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Requirement>> createRequirement(@RequestBody Requirement requirement, Authentication auth) {
        String user = auth != null ? auth.getName() : "Client Admin";
        Requirement created = requirementService.createRequirement(requirement, user);
        return ResponseEntity.ok(ApiResponse.success("Requirement submitted for approval", created));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<Requirement>> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            Authentication auth) {
        RequirementStatus status = RequirementStatus.valueOf(body.get("status").toUpperCase());
        String reason = body.get("reason");
        String user = auth != null ? auth.getName() : "Approver";
        Requirement updated = requirementService.updateStatus(id, status, reason, user);
        return ResponseEntity.ok(ApiResponse.success("Requirement status updated", updated));
    }
}
