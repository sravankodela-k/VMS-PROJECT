package com.vms.submission;

import com.vms.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/submissions")
public class SubmissionController {

    private final SubmissionService submissionService;

    public SubmissionController(SubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Submission>>> getAllSubmissions(
            @RequestParam(required = false) Long vendorId,
            @RequestParam(required = false) Long requirementId) {
        if (vendorId != null) {
            return ResponseEntity.ok(ApiResponse.success(submissionService.getSubmissionsByVendor(vendorId)));
        }
        if (requirementId != null) {
            return ResponseEntity.ok(ApiResponse.success(submissionService.getSubmissionsByRequirement(requirementId)));
        }
        return ResponseEntity.ok(ApiResponse.success(submissionService.getAllSubmissions()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Submission>> getSubmissionById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(submissionService.getSubmissionById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Submission>> createSubmission(@RequestBody Submission submission, Authentication auth) {
        String user = auth != null ? auth.getName() : "Vendor Recruiter";
        Submission created = submissionService.createSubmission(submission, user);
        return ResponseEntity.ok(ApiResponse.success("Candidate submitted successfully", created));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<Submission>> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            Authentication auth) {
        SubmissionStatus status = SubmissionStatus.valueOf(body.get("status").toUpperCase());
        String reason = body.get("reason");
        String user = auth != null ? auth.getName() : "Recruiter";
        Submission updated = submissionService.updateStatus(id, status, reason, user);
        return ResponseEntity.ok(ApiResponse.success("Submission status updated", updated));
    }
}
