package com.example.potla_vms.auth.service;

import com.example.potla_vms.auth.dto.ChangePasswordRequest;
import com.example.potla_vms.auth.dto.ForgotPasswordRequest;
import com.example.potla_vms.auth.dto.LoginRequest;
import com.example.potla_vms.auth.dto.LoginResponse;
import com.example.potla_vms.auth.dto.ResetPasswordRequest;
import com.example.potla_vms.auth.dto.UpdateProfileRequest;
import com.example.potla_vms.auth.dto.UserProfileResponse;
import com.example.potla_vms.auth.dto.VerifyOtpRequest;
import com.example.potla_vms.common.util.ClientInfo;

public interface AuthService {

    LoginResponse login(LoginRequest request, ClientInfo client);

    LoginResponse verifyOtp(VerifyOtpRequest request, ClientInfo client);

    void logout(ClientInfo client);

    void forgotPassword(ForgotPasswordRequest request, ClientInfo client);

    void resetPassword(ResetPasswordRequest request, ClientInfo client);

    void changePassword(ChangePasswordRequest request, ClientInfo client);

    UserProfileResponse getProfile();

    UserProfileResponse updateProfile(UpdateProfileRequest request);
}
