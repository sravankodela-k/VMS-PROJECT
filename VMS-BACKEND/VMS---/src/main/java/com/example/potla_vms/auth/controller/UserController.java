package com.example.potla_vms.auth.controller;

import java.net.URI;
import java.util.Set;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.auth.dto.AdminResetPasswordRequest;
import com.example.potla_vms.auth.dto.UserCreateRequest;
import com.example.potla_vms.auth.dto.UserResponse;
import com.example.potla_vms.auth.dto.UserStatusRequest;
import com.example.potla_vms.auth.dto.UserUpdateRequest;
import com.example.potla_vms.auth.service.UserService;
import com.example.potla_vms.common.response.ApiResponse;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.common.util.ClientInfo;
import com.example.potla_vms.common.util.PageRequestFactory;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final Set<String> SORT_FIELDS = Set.of("id", "email", "fullName", "status", "createdAt", "lastLoginAt");

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('USER_VIEW')")
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort) {
        Pageable pageable = PageRequestFactory.of(page, size, sort, SORT_FIELDS, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ResponseEntity.ok(ApiResponse.ok("Users loaded", userService.search(q, role, status, pageable)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_VIEW')")
    public ResponseEntity<ApiResponse<UserResponse>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("User loaded", userService.get(id)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('USER_CREATE')")
    public ResponseEntity<ApiResponse<UserResponse>> create(@Valid @RequestBody UserCreateRequest request) {
        UserResponse created = userService.create(request);
        return ResponseEntity.created(URI.create("/api/users/" + created.id()))
                .body(ApiResponse.ok("User created. They must change the password at first sign-in.", created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_UPDATE')")
    public ResponseEntity<ApiResponse<UserResponse>> update(@PathVariable Long id,
                                                            @Valid @RequestBody UserUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("User updated", userService.update(id, request)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('USER_STATUS')")
    public ResponseEntity<ApiResponse<UserResponse>> changeStatus(@PathVariable Long id,
                                                                  @Valid @RequestBody UserStatusRequest request,
                                                                  HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("User status updated",
                userService.changeStatus(id, request.status(), ClientInfo.from(http))));
    }

    @PostMapping("/{id}/unlock")
    @PreAuthorize("hasAuthority('USER_UNLOCK')")
    public ResponseEntity<ApiResponse<UserResponse>> unlock(@PathVariable Long id, HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("Account unlocked", userService.unlock(id, ClientInfo.from(http))));
    }

    @PostMapping("/{id}/reset-password")
    @PreAuthorize("hasAuthority('USER_RESET_PASSWORD')")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@PathVariable Long id,
                                                           @Valid @RequestBody AdminResetPasswordRequest request,
                                                           HttpServletRequest http) {
        userService.adminResetPassword(id, request.newPassword(), ClientInfo.from(http));
        return ResponseEntity.ok(ApiResponse.ok("Temporary password set. The user must change it at next sign-in."));
    }
}
