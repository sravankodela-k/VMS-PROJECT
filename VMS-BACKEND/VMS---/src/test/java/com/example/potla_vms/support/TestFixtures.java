package com.example.potla_vms.support;

import java.util.List;

import org.springframework.test.util.ReflectionTestUtils;

import com.example.potla_vms.auth.entity.Role;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.common.config.AppProperties;

public final class TestFixtures {

    public static final String SECRET = "unit-test-secret-key-that-is-at-least-32-chars-long";

    private TestFixtures() {
    }

    public static AppProperties props() {
        return props(false, 5, 3);
    }

    public static AppProperties props(boolean otpEnabled, int maxFailed, int maxRequests) {
        return new AppProperties(
                new AppProperties.Jwt(SECRET, "vms-test"),
                new AppProperties.Session(480, 30, 2),
                new AppProperties.Lockout(maxFailed, 15),
                new AppProperties.Otp(otpEnabled, 5, 3),
                new AppProperties.PasswordReset(30),
                new AppProperties.RateLimit(true, maxRequests, 60),
                new AppProperties.Cors(List.of("http://localhost:3000")),
                new AppProperties.Mail(false, "no-reply@vms.local"),
                new AppProperties.Bootstrap("superadmin@vms.local", "Super Admin", ""),
                new AppProperties.Storage("./target/test-storage", 5),
                new AppProperties.ClientSettings(List.of("INCORPORATION_CERTIFICATE"), true),
                "http://localhost:3000");
    }

    public static AppProperties propsWithStorage(String storageRoot) {
        AppProperties base = props();
        return new AppProperties(base.jwt(), base.session(), base.lockout(), base.otp(), base.passwordReset(),
                base.rateLimit(), base.cors(), base.mail(), base.bootstrap(),
                new AppProperties.Storage(storageRoot, 5), base.client(), base.frontendUrl());
    }

    public static Role role(long id, String name, boolean system) {
        Role r = new Role();
        ReflectionTestUtils.setField(r, "id", id);
        r.setName(name);
        r.setDisplayName(name);
        r.setSystemRole(system);
        return r;
    }

    public static User user(long id, String email, Role role, String passwordHash) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", id);
        u.setEmail(email);
        u.setFullName("Test " + id);
        u.setRole(role);
        u.setStatus(UserStatus.ACTIVE);
        u.setPasswordHash(passwordHash);
        return u;
    }
}
