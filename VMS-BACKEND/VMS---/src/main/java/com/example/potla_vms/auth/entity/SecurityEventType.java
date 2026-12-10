package com.example.potla_vms.auth.entity;

/** Login history and security events (module M1: "Login history and security events"). */
public enum SecurityEventType {
    LOGIN_SUCCESS,
    LOGIN_FAILED,
    LOGIN_BLOCKED,
    OTP_SENT,
    OTP_FAILED,
    LOGOUT,
    ACCOUNT_LOCKED,
    ACCOUNT_UNLOCKED,
    ACCOUNT_ACTIVATED,
    ACCOUNT_DEACTIVATED,
    PASSWORD_RESET_REQUESTED,
    PASSWORD_RESET_COMPLETED,
    PASSWORD_CHANGED,
    PASSWORD_RESET_BY_ADMIN,
    SESSION_REVOKED,
    SESSION_EXPIRED
}
