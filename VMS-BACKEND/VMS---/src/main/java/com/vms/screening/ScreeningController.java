package com.vms.screening;

import com.vms.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/screenings")
public class ScreeningController {

    private final ScreeningService screeningService;

    public ScreeningController(ScreeningService screeningService) {
        this.screeningService = screeningService;
    }

    @GetMapping("/submission/{submissionId}")
    public ResponseEntity<ApiResponse<List<Screening>>> getBySubmission(@PathVariable Long submissionId) {
        return ResponseEntity.ok(ApiResponse.success(screeningService.getScreeningsBySubmission(submissionId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Screening>> recordScreening(@RequestBody Screening screening, Authentication auth) {
        String user = auth != null ? auth.getName() : "Internal Recruiter";
        Screening recorded = screeningService.recordScreening(screening, user);
        return ResponseEntity.ok(ApiResponse.success("Screening recorded successfully", recorded));
    }
}
