package com.example.potla_vms.auth.controller;

import java.time.LocalDate;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.auth.dto.LoginHistoryResponse;
import com.example.potla_vms.auth.entity.SecurityEventType;
import com.example.potla_vms.auth.service.LoginHistoryService;
import com.example.potla_vms.common.response.ApiResponse;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.common.security.SecurityUtils;
import com.example.potla_vms.common.util.PageRequestFactory;

/** Login history and security events. */
@RestController
@RequestMapping("/api/login-history")
public class LoginHistoryController {

    private final LoginHistoryService service;

    public LoginHistoryController(LoginHistoryService service) {
        this.service = service;
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<PageResponse<LoginHistoryResponse>>> mine(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int safeSize = Math.min(Math.max(size, 1), PageRequestFactory.MAX_PAGE_SIZE);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(ApiResponse.ok("Login history loaded",
                service.forUser(SecurityUtils.requireCurrentUser().userId(), pageable)));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SECURITY_EVENT_VIEW_ALL')")
    public ResponseEntity<ApiResponse<PageResponse<LoginHistoryResponse>>> search(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) SecurityEventType eventType,
            @RequestParam(required = false) Boolean success,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        int safeSize = Math.min(Math.max(size, 1), PageRequestFactory.MAX_PAGE_SIZE);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(ApiResponse.ok("Security events loaded",
                service.search(userId, email, eventType, success, from, to, pageable)));
    }
}
