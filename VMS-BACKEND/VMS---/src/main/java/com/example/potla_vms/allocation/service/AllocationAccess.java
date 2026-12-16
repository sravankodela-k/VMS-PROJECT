package com.example.potla_vms.allocation.service;

import org.springframework.stereotype.Component;

import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.common.security.SecurityUtils;
import com.example.potla_vms.vendor.repository.VendorUserRepository;

/** Resolves the signed-in user into an {@link AllocationActor} and checks authorities (same pattern as Module 4). */
@Component
public class AllocationAccess {

    private final UserRepository userRepository;
    private final VendorUserRepository vendorUserRepository;

    public AllocationAccess(UserRepository userRepository, VendorUserRepository vendorUserRepository) {
        this.userRepository = userRepository;
        this.vendorUserRepository = vendorUserRepository;
    }

    public AllocationActor currentActor() {
        Long userId = SecurityUtils.requireCurrentUser().userId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ForbiddenOperationException("ACCESS_DENIED", "Access denied."));
        boolean clientUser = user.getClientId() != null;
        boolean vendor = !clientUser && RoleNames.VENDOR.equals(user.getRole().getName());
        Long vendorId = vendor
                ? vendorUserRepository.findByUser_Id(userId).map(vu -> vu.getVendor().getId()).orElse(null)
                : null;
        return new AllocationActor(user, clientUser, vendor, vendorId);
    }

    public void requireAuthority(String authority) {
        if (!SecurityUtils.hasAuthority(authority)) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "You do not have permission to perform this action.");
        }
    }

    /** A vendor user must belong to an agency; returns that agency id. */
    public Long requireVendorId(AllocationActor actor) {
        if (actor.vendorId() == null) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "Your account is not linked to a vendor agency.");
        }
        return actor.vendorId();
    }
}
