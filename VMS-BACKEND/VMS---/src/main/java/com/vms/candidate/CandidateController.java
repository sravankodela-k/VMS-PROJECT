package com.vms.candidate;

import com.vms.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/candidates")
public class CandidateController {

    private final CandidateService candidateService;

    public CandidateController(CandidateService candidateService) {
        this.candidateService = candidateService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Candidate>>> getAllCandidates(@RequestParam(required = false) Long vendorId) {
        if (vendorId != null) {
            return ResponseEntity.ok(ApiResponse.success(candidateService.getCandidatesByVendor(vendorId)));
        }
        return ResponseEntity.ok(ApiResponse.success(candidateService.getAllCandidates()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Candidate>> getCandidateById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(candidateService.getCandidateById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Candidate>> createCandidate(@RequestBody Candidate candidate, Authentication auth) {
        String user = auth != null ? auth.getName() : "Recruiter";
        Candidate created = candidateService.createCandidate(candidate, user);
        return ResponseEntity.ok(ApiResponse.success("Candidate created successfully", created));
    }
}
