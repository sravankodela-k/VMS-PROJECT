package com.example.potla_vms.requirement.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.common.response.ApiResponse;
import com.example.potla_vms.requirement.dto.ApprovalLevelResponse;
import com.example.potla_vms.requirement.dto.ApprovalWorkflowRequest;
import com.example.potla_vms.requirement.service.ApprovalLevelService;

import jakarta.validation.Valid;

/** Approval sequence configuration (single-level and multi-level approval workflows). */
@RestController
@RequestMapping("/api/approval-levels")
public class ApprovalLevelController {

    private final ApprovalLevelService levelService;

    public ApprovalLevelController(ApprovalLevelService levelService) {
        this.levelService = levelService;
    }

    @GetMapping("/default")
    @PreAuthorize("hasAuthority('APPROVAL_CONFIG_MANAGE')")
    public ResponseEntity<ApiResponse<List<ApprovalLevelResponse>>> listDefault() {
        return ResponseEntity.ok(ApiResponse.ok("Default approval workflow loaded", levelService.listDefault()));
    }

    @GetMapping("/client/{clientId}")
    @PreAuthorize("hasAuthority('APPROVAL_CONFIG_MANAGE')")
    public ResponseEntity<ApiResponse<List<ApprovalLevelResponse>>> listForClient(@PathVariable Long clientId) {
        return ResponseEntity.ok(ApiResponse.ok("Client approval workflow loaded", levelService.listForClient(clientId)));
    }

    @GetMapping("/effective")
    public ResponseEntity<ApiResponse<List<ApprovalLevelResponse>>> effective(
            @RequestParam(required = false) Long clientId) {
        return ResponseEntity.ok(ApiResponse.ok("Effective approval workflow loaded",
                levelService.effectiveForClient(clientId)));
    }

    @PutMapping
    @PreAuthorize("hasAuthority('APPROVAL_CONFIG_MANAGE')")
    public ResponseEntity<ApiResponse<List<ApprovalLevelResponse>>> saveWorkflow(
            @Valid @RequestBody ApprovalWorkflowRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Approval workflow saved", levelService.saveWorkflow(request)));
    }

    @DeleteMapping("/client/{clientId}")
    @PreAuthorize("hasAuthority('APPROVAL_CONFIG_MANAGE')")
    public ResponseEntity<ApiResponse<Void>> resetClient(@PathVariable Long clientId) {
        levelService.resetClientToDefault(clientId);
        return ResponseEntity.ok(ApiResponse.ok("Client approval workflow reset to platform default"));
    }
}
