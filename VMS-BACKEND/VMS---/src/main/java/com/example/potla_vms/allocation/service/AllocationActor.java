package com.example.potla_vms.allocation.service;

import com.example.potla_vms.auth.entity.User;

/**
 * Who is calling: VMS staff, a vendor agency user (with their agency id) or a client company user.
 * Created only by {@link AllocationAccess}.
 */
public record AllocationActor(User user, boolean clientUser, boolean vendor, Long vendorId) {

    public boolean staff() {
        return !clientUser && !vendor;
    }

    public Long clientId() {
        return user.getClientId();
    }
}
