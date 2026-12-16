package com.vms.interview;

import com.vms.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/interviews")
public class InterviewController {

    private final InterviewService interviewService;

    public InterviewController(InterviewService interviewService) {
        this.interviewService = interviewService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Interview>>> getAllInterviews(@RequestParam(required = false) Long submissionId) {
        if (submissionId != null) {
            return ResponseEntity.ok(ApiResponse.success(interviewService.getInterviewsBySubmission(submissionId)));
        }
        return ResponseEntity.ok(ApiResponse.success(interviewService.getAllInterviews()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Interview>> scheduleInterview(@RequestBody Interview interview, Authentication auth) {
        String user = auth != null ? auth.getName() : "Client Coordinator";
        Interview created = interviewService.scheduleInterview(interview, user);
        return ResponseEntity.ok(ApiResponse.success("Interview scheduled successfully", created));
    }

    @PatchMapping("/{id}/feedback")
    public ResponseEntity<ApiResponse<Interview>> submitFeedback(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            Authentication auth) {
        String feedback = (String) body.get("feedback");
        Integer rating = body.get("rating") != null ? Integer.valueOf(body.get("rating").toString()) : 4;
        InterviewStatus status = InterviewStatus.valueOf(((String) body.get("status")).toUpperCase());
        String user = auth != null ? auth.getName() : "Interviewer";

        Interview updated = interviewService.submitFeedback(id, feedback, rating, status, user);
        return ResponseEntity.ok(ApiResponse.success("Interview feedback submitted", updated));
    }
}
