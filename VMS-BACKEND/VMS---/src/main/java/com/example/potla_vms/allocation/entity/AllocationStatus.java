package com.example.potla_vms.allocation.entity;

/** Lifecycle of one vendor allocation. */
public enum AllocationStatus {
    PENDING,
    ACCEPTED,
    DECLINED,
    EXPIRED,
    REVOKED;

    /** Live allocations still count against the vendor cap and block a duplicate offer to the same vendor. */
    public boolean isLive() {
        return this == PENDING || this == ACCEPTED;
    }

    /** Declined, expired and revoked allocations may be reassigned. */
    public boolean isReassignable() {
        return this == DECLINED || this == EXPIRED || this == REVOKED;
    }
}
