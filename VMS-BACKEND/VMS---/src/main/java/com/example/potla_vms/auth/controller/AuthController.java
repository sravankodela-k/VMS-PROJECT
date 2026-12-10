package com.example.potla_vms.auth.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.potla_vms.auth.dto.ChangePasswordRequest;
import com.example.potla_vms.auth.dto.ForgotPasswordRequest;
import com.example.potla_vms.auth.dto.LoginRequest;
import com.example.potla_vms.auth.dto.LoginResponse;
import com.example.potla_vms.auth.dto.ResetPasswordRequest;
import com.example.potla_vms.auth.dto.UpdateProfileRequest;
import com.example.potla_vms.auth.dto.UserProfileResponse;
import com.example.potla_vms.auth.dto.VerifyOtpRequest;
import com.example.potla_vms.auth.service.AuthService;
import com.example.potla_vms.common.response.ApiResponse;
import com.example.potla_vms.common.util.ClientInfo;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request,
                                                            HttpServletRequest http) {
        LoginResponse response = authService.login(request, ClientInfo.from(http));
        String message = response.otpRequired() ? "Verification code sent" : "Login successful";
        return ResponseEntity.ok(ApiResponse.ok(message, response));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<ApiResponse<LoginResponse>> verifyOtp(@Valid @RequestBody VerifyOtpRequest request,
                                                                HttpServletRequest http) {
        return ResponseEntity.ok(ApiResponse.ok("Login successful", authService.verifyOtp(request, ClientInfo.from(http))));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest http) {
        authService.logout(ClientInfo.from(http));
        return ResponseEntity.ok(ApiResponse.ok("Logged out successfully"));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request,
                                                            HttpServletRequest http) {
        authService.forgotPassword(request, ClientInfo.from(http));
        return ResponseEntity.ok(ApiResponse.ok(
                "If an account exists for this email, a password reset link has been sent."));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request,
                                                           HttpServletRequest http) {
        authService.resetPassword(request, ClientInfo.from(http));
        return ResponseEntity.ok(ApiResponse.ok("Password reset successfully. You can now sign in."));
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                                            HttpServletRequest http) {
        authService.changePassword(request, ClientInfo.from(http));
        return ResponseEntity.ok(ApiResponse.ok("Password changed successfully. Other devices were signed out."));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileResponse>> me() {
        return ResponseEntity.ok(ApiResponse.ok("Profile loaded", authService.getProfile()));
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateMe(@Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", authService.updateProfile(request)));
    }
}
