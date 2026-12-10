package com.example.potla_vms.common.mail;

public interface EmailService {

    void sendPasswordReset(String to, String fullName, String resetLink, int expiryMinutes);

    /** Plain-text notification (e.g. client approved / rejected). */
    void sendMessage(String to, String subject, String body);

    void sendLoginOtp(String to, String fullName, String otp, int expiryMinutes);
}
