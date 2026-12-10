package com.example.potla_vms.requirement.controller;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.potla_vms.common.document.DocumentResponse;
import com.example.potla_vms.common.document.DocumentService;
import com.example.potla_vms.common.response.ApiResponse;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.common.util.PageRequestFactory;
import com.example.potla_vms.requirement.dto.ApprovalDecisionRequest;
import com.example.potla_vms.requirement.dto.RequirementApprovalResponse;
import com.example.potla_vms.requirement.dto.RequirementDashboardStatsResponse;
import com.example.potla_vms.requirement.dto.RequirementHistoryResponse;
import com.example.potla_vms.requirement.dto.RequirementRequest;
import com.example.potla_vms.requirement.dto.RequirementResponse;
import com.example.potla_vms.requirement.dto.RequirementStatusChangeRequest;
import com.example.potla_vms.requirement.dto.RequirementSummaryResponse;
import com.example.potla_vms.requirement.service.RequirementService;

import jakarta.validation.Valid;

/** Module 4: Hiring requirements, approvals, lifecycle management, history and attachments. */
@RestController
@RequestMapping("/api/requirements")
public class RequirementController {

    private static final Set<String> SORT_FIELDS = Set.of(
            "id", "requirementCode", "title", "status", "priority", "openings", "minCtc", "maxCtc",
            "submittedAt", "createdAt", "updatedAt");

    private final RequirementService requirementService;

    public RequirementController(RequirementService requirementService) {
        this.requirementService = requirementService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<RequirementSummaryResponse>>> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long clientId,
            @RequestParam(required = false) String workMode,
            @RequestParam(required = false) String employmentType,
            @RequestParam(required = false) String skill,
            @RequestParam(defaultValue = "false") boolean pendingMyApproval,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort) {
        Pageable pageable = PageRequestFactory.of(page, size, sort, SORT_FIELDS,
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(ApiResponse.ok("Requirements loaded",
                requirementService.search(q, status, clientId, workMode, employmentType, skill, pendingMyApproval, pageable)));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<RequirementDashboardStatsResponse>> stats() {
        return ResponseEntity.ok(ApiResponse.ok("Requirement stats loaded", requirementService.dashboardStats()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<RequirementResponse>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Requirement loaded", requirementService.get(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<RequirementResponse>> create(@Valid @RequestBody RequirementRequest request) {
        RequirementResponse created = requirementService.create(request);
        String msg = request.submit() ? "Requirement created and submitted for approval" : "Requirement saved as draft";
        return ResponseEntity.status(201).body(ApiResponse.ok(msg, created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<RequirementResponse>> update(@PathVariable Long id,
                                                                 @Valid @RequestBody RequirementRequest request) {
        RequirementResponse updated = requirementService.update(id, request);
        String msg = request.submit() ? "Requirement updated and submitted for approval" : "Requirement updated";
        return ResponseEntity.ok(ApiResponse.ok(msg, updated));
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<ApiResponse<RequirementResponse>> submit(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Requirement submitted for approval", requirementService.submit(id)));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<RequirementResponse>> approve(@PathVariable Long id,
                                                                  @Valid @RequestBody(required = false) ApprovalDecisionRequest request) {
        RequirementResponse result = requirementService.approve(id, request);
        String msg = "OPEN".equals(result.status())
                ? "Requirement approved and opened for allocation"
                : "Approval level completed; forwarded to next level";
        return ResponseEntity.ok(ApiResponse.ok(msg, result));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<ApiResponse<RequirementResponse>> reject(@PathVariable Long id,
                                                                 @Valid @RequestBody(required = false) ApprovalDecisionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Requirement rejected", requirementService.reject(id, request)));
    }

    @PostMapping("/{id}/hold")
    public ResponseEntity<ApiResponse<RequirementResponse>> hold(@PathVariable Long id,
                                                               @Valid @RequestBody RequirementStatusChangeRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Requirement put on hold", requirementService.hold(id, request)));
    }

    @PostMapping("/{id}/reopen")
    public ResponseEntity<ApiResponse<RequirementResponse>> reopen(@PathVariable Long id,
                                                                 @RequestBody(required = false) ApprovalDecisionRequest request) {
        String reason = request == null ? null : request.comments();
        return ResponseEntity.ok(ApiResponse.ok("Requirement reopened", requirementService.reopen(id, reason)));
    }

    @PostMapping("/{id}/close")
    public ResponseEntity<ApiResponse<RequirementResponse>> close(@PathVariable Long id,
                                                                @Valid @RequestBody RequirementStatusChangeRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Requirement closed", requirementService.close(id, request)));
    }

    @GetMapping("/{id}/approvals")
    public ResponseEntity<ApiResponse<List<RequirementApprovalResponse>>> approvals(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Approval history loaded", requirementService.approvals(id)));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<ApiResponse<List<RequirementHistoryResponse>>> history(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Requirement history loaded", requirementService.history(id)));
    }

    @GetMapping("/{id}/attachments")
    public ResponseEntity<ApiResponse<List<DocumentResponse>>> listAttachments(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Attachments loaded", requirementService.listAttachments(id)));
    }

    @PostMapping(value = "/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DocumentResponse>> uploadAttachment(
            @PathVariable Long id,
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) String documentType,
            @RequestParam(required = false) String description) {
        return ResponseEntity.status(201).body(ApiResponse.ok("Attachment uploaded",
                requirementService.uploadAttachment(id, file, documentType, description)));
    }

    @GetMapping("/{id}/attachments/{documentId}/download")
    public ResponseEntity<Resource> downloadAttachment(@PathVariable Long id, @PathVariable Long documentId) {
        DocumentService.Download file = requirementService.downloadAttachment(id, documentId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .contentLength(file.size())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.fileName(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(file.resource());
    }

    @DeleteMapping("/{id}/attachments/{documentId}")
    public ResponseEntity<ApiResponse<Void>> deleteAttachment(@PathVariable Long id, @PathVariable Long documentId) {
        requirementService.deleteAttachment(id, documentId);
        return ResponseEntity.ok(ApiResponse.ok("Attachment deleted"));
    }
}
