package com.example.potla_vms.client.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.auth.dto.AdminResetPasswordRequest;
import com.example.potla_vms.auth.dto.UserResponse;
import com.example.potla_vms.auth.dto.UserStatusRequest;
import com.example.potla_vms.client.dto.ClientUserCreateRequest;
import com.example.potla_vms.client.dto.ClientUserUpdateRequest;
import com.example.potla_vms.client.service.ClientAccessService;
import com.example.potla_vms.client.service.ClientUserService;
import com.example.potla_vms.common.response.ApiResponse;

import jakarta.validation.Valid;

/** Client user management (company administrator or VMS staff with CLIENT_USER_MANAGE). */
@RestController
@RequestMapping("/api/clients/{ref}/users")
public class ClientUserController {

    private final ClientAccessService access;
    private final ClientUserService userService;

    public ClientUserController(ClientAccessService access, ClientUserService userService) {
        this.access = access;
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<UserResponse>>> list(@PathVariable String ref) {
        return ResponseEntity.ok(ApiResponse.ok("Users loaded", userService.list(access.forUsers(ref, false))));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UserResponse>> create(@PathVariable String ref,
                                                            @Valid @RequestBody ClientUserCreateRequest request) {
        return ResponseEntity.status(201).body(ApiResponse.ok("User created. They must change the password at first sign-in.",
                userService.create(access.forUsers(ref, true), request)));
    }

    @PutMapping("/{userId}")
    public ResponseEntity<ApiResponse<UserResponse>> update(@PathVariable String ref, @PathVariable Long userId,
                                                            @Valid @RequestBody ClientUserUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("User updated",
                userService.update(access.forUsers(ref, true), userId, request)));
    }

    @PatchMapping("/{userId}/status")
    public ResponseEntity<ApiResponse<UserResponse>> changeStatus(@PathVariable String ref, @PathVariable Long userId,
                                                                  @Valid @RequestBody UserStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("User status updated",
                userService.changeStatus(access.forUsers(ref, true), userId, request.status())));
    }

    @PostMapping("/{userId}/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@PathVariable String ref, @PathVariable Long userId,
                                                           @Valid @RequestBody AdminResetPasswordRequest request) {
        userService.resetPassword(access.forUsers(ref, true), userId, request.newPassword());
        return ResponseEntity.ok(ApiResponse.ok("Temporary password set. The user must change it at next sign-in."));
    }
}
