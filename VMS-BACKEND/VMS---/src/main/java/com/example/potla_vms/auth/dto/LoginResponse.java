package com.example.potla_vms.auth.dto;

import java.time.Instant;

/**
 * Result of a login attempt: either a finished login (accessToken + user) or, when OTP is enabled,
 * an OTP challenge that must be completed through /api/auth/verify-otp.
 */
public record LoginResponse(boolean otpRequired, String challengeId, String maskedEmail, Integer otpExpiryMinutes,
                            String accessToken, String tokenType, Instant expiresAt, Integer idleTimeoutMinutes,
                            UserProfileResponse user) {

    public static LoginResponse otpChallenge(String challengeId, String maskedEmail, int expiryMinutes) {
        return new LoginResponse(true, challengeId, maskedEmail, expiryMinutes, null, null, null, null, null);
    }

    public static LoginResponse authenticated(String token, Instant expiresAt, int idleTimeoutMinutes,
                                              UserProfileResponse user) {
        return new LoginResponse(false, null, null, null, token, "Bearer", expiresAt, idleTimeoutMinutes, user);
    }
}
