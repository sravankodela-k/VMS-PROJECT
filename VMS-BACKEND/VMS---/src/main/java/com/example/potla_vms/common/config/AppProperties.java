package com.example.potla_vms.common.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Type-safe binding of every "app.*" property (see application.properties). */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @DefaultValue Jwt jwt,
        @DefaultValue Session session,
        @DefaultValue Lockout lockout,
        @DefaultValue Otp otp,
        @DefaultValue PasswordReset passwordReset,
        @DefaultValue RateLimit rateLimit,
        @DefaultValue Cors cors,
        @DefaultValue Mail mail,
        @DefaultValue Bootstrap bootstrap,
        @DefaultValue Storage storage,
        @DefaultValue ClientSettings client,
        @DefaultValue("http://localhost:3000") String frontendUrl) {

    public record Jwt(@DefaultValue("") String secret, @DefaultValue("vms-platform") String issuer) {
    }

    public record Session(@DefaultValue("480") int absoluteTimeoutMinutes,
                          @DefaultValue("30") int idleTimeoutMinutes,
                          @DefaultValue("5") int maxConcurrent) {
    }

    public record Lockout(@DefaultValue("5") int maxFailedAttempts, @DefaultValue("15") int lockMinutes) {
    }

    public record Otp(@DefaultValue("false") boolean enabled,
                      @DefaultValue("5") int expiryMinutes,
                      @DefaultValue("5") int maxAttempts) {
    }

    public record PasswordReset(@DefaultValue("30") int expiryMinutes) {
    }

    public record RateLimit(@DefaultValue("true") boolean enabled,
                            @DefaultValue("10") int maxRequests,
                            @DefaultValue("60") int windowSeconds) {
    }

    public record Cors(@DefaultValue("http://localhost:3000") List<String> allowedOrigins) {
    }

    public record Mail(@DefaultValue("false") boolean enabled,
                       @DefaultValue("no-reply@vms.local") String from) {
    }

    /** Where uploaded files (KYC documents) are kept. Must be outside any publicly served folder. */
    public record Storage(@DefaultValue("./vms-storage") String root, @DefaultValue("5") int maxFileSizeMb) {
    }

    public record ClientSettings(@DefaultValue("INCORPORATION_CERTIFICATE") List<String> requiredDocuments,
                                 @DefaultValue("true") boolean allowResubmission) {
    }

    public record Bootstrap(@DefaultValue("superadmin@vms.local") String superAdminEmail,
                            @DefaultValue("Super Admin") String superAdminName,
                            @DefaultValue("") String superAdminPassword) {
    }
}
