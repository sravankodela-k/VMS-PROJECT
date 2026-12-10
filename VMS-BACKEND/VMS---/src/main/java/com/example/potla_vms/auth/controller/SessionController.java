package com.example.potla_vms.auth.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.auth.dto.SessionResponse;
import com.example.potla_vms.auth.service.SessionService;
import com.example.potla_vms.common.response.ApiResponse;
import com.example.potla_vms.common.security.AuthenticatedUser;
import com.example.potla_vms.common.security.SecurityUtils;
import com.example.potla_vms.common.util.ClientInfo;

import jakarta.servlet.http.HttpServletRequest;

/** Session timeout and device/session control. */
@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    private final SessionService sessionService;

    public SessionController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<List<SessionResponse>>> mySessions() {
        AuthenticatedUser me = SecurityUtils.requireCurrentUser();
        return ResponseEntity.ok(ApiResponse.ok("Sessions loaded",
                sessionService.listActiveSessions(me.userId(), me.sessionId())));
    }

    /** Sign out every other device (keeps the current one). */
    @DeleteMapping("/me/others")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> revokeMyOtherSessions(HttpServletRequest http) {
        AuthenticatedUser me = SecurityUtils.requireCurrentUser();
        int count = sessionService.revokeOtherSessions(me.userId(), me.sessionId(), "SIGNED_OUT_OTHER_DEVICES",
                ClientInfo.from(http));
        return ResponseEntity.ok(ApiResponse.ok("Other devices signed out", Map.of("revoked", count)));
    }

    @DeleteMapping("/me/{sessionId}")
    public ResponseEntity<ApiResponse<Void>> revokeMySession(@PathVariable String sessionId, HttpServletRequest http) {
        AuthenticatedUser me = SecurityUtils.requireCurrentUser();
        sessionService.revokeSession(me.userId(), sessionId, "SIGNED_OUT_BY_USER", ClientInfo.from(http));
        return ResponseEntity.ok(ApiResponse.ok("Device signed out"));
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAuthority('SESSION_VIEW_ALL')")
    public ResponseEntity<ApiResponse<List<SessionResponse>>> userSessions(@PathVariable Long userId) {
        return ResponseEntity.ok(ApiResponse.ok("Sessions loaded", sessionService.listActiveSessions(userId, null)));
    }

    @DeleteMapping("/user/{userId}")
    @PreAuthorize("hasAuthority('SESSION_REVOKE_ANY')")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> revokeAllUserSessions(@PathVariable Long userId,
                                                                                  HttpServletRequest http) {
        int count = sessionService.revokeOtherSessions(userId, null, "REVOKED_BY_ADMIN", ClientInfo.from(http));
        return ResponseEntity.ok(ApiResponse.ok("All sessions of the user were signed out", Map.of("revoked", count)));
    }

    @DeleteMapping("/user/{userId}/{sessionId}")
    @PreAuthorize("hasAuthority('SESSION_REVOKE_ANY')")
    public ResponseEntity<ApiResponse<Void>> revokeUserSession(@PathVariable Long userId, @PathVariable String sessionId,
                                                               HttpServletRequest http) {
        sessionService.revokeSession(userId, sessionId, "REVOKED_BY_ADMIN", ClientInfo.from(http));
        return ResponseEntity.ok(ApiResponse.ok("Device signed out"));
    }
}
