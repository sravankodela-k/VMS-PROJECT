package com.example.potla_vms.auth.service;

public enum SessionCheckResult {
    VALID,
    NOT_FOUND,
    REVOKED,
    EXPIRED,
    IDLE_TIMEOUT
}
