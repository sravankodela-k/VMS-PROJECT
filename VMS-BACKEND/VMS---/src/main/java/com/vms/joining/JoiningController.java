package com.vms.joining;

import com.vms.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/joinings")
public class JoiningController {

    private final JoiningService joiningService;

    public JoiningController(JoiningService joiningService) {
        this.joiningService = joiningService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Joining>>> getAllJoinings() {
        return ResponseEntity.ok(ApiResponse.success(joiningService.getAllJoinings()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Joining>> getJoiningById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(joiningService.getJoiningById(id)));
    }

    @PostMapping("/from-offer/{offerId}")
    public ResponseEntity<ApiResponse<Joining>> createFromOffer(@PathVariable Long offerId, Authentication auth) {
        String user = auth != null ? auth.getName() : "Internal Recruiter";
        Joining created = joiningService.createJoiningForOffer(offerId, user);
        return ResponseEntity.ok(ApiResponse.success("Joining initiated", created));
    }

    @PatchMapping("/{id}/confirm")
    public ResponseEntity<ApiResponse<Joining>> confirmJoining(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            Authentication auth) {
        LocalDate actualDate = body.get("actualJoiningDate") != null ? LocalDate.parse(body.get("actualJoiningDate")) : LocalDate.now();
        String bgvStatus = body.get("bgvStatus");
        String notes = body.get("notes");
        String user = auth != null ? auth.getName() : "Client Admin";

        Joining updated = joiningService.confirmJoining(id, actualDate, bgvStatus, notes, user);
        return ResponseEntity.ok(ApiResponse.success("Candidate confirmed as joined", updated));
    }

    @PatchMapping("/{id}/outcome")
    public ResponseEntity<ApiResponse<Joining>> markOutcome(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            Authentication auth) {
        JoiningStatus status = JoiningStatus.valueOf(body.get("status").toUpperCase());
        String reason = body.get("reason");
        String user = auth != null ? auth.getName() : "Client Admin";

        Joining updated = joiningService.markNoShowOrDropOff(id, status, reason, user);
        return ResponseEntity.ok(ApiResponse.success("Joining outcome updated", updated));
    }
}
