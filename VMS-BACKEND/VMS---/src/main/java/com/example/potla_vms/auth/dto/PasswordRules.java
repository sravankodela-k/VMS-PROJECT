package com.example.potla_vms.auth.dto;

/** Password policy shared by every request that accepts a new password. */
public final class PasswordRules {

    public static final String REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,64}$";
    public static final String MESSAGE =
            "Password must be 8-64 characters and include an uppercase letter, a lowercase letter, a number and a special character";

    private PasswordRules() {
    }
}
