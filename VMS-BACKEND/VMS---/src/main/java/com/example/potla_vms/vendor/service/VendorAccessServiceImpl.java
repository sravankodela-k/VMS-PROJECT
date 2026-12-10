package com.example.potla_vms.vendor.service;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.security.AuthenticatedUser;
import com.example.potla_vms.common.security.SecurityUtils;
import com.example.potla_vms.vendor.entity.VendorUser;
import com.example.potla_vms.vendor.repository.VendorUserRepository;

@Service
public class VendorAccessServiceImpl implements VendorAccessService {

    private final UserRepository userRepository;
    private final VendorUserRepository vendorUserRepository;

    public VendorAccessServiceImpl(UserRepository userRepository, VendorUserRepository vendorUserRepository) {
        this.userRepository = userRepository;
        this.vendorUserRepository = vendorUserRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public VendorAccess forRead(String ref) {
        return resolve(ref, "VENDOR_VIEW", false);
    }

    @Override
    @Transactional(readOnly = true)
    public VendorAccess forWrite(String ref) {
        return resolve(ref, "VENDOR_UPDATE", true);
    }

    @Override
    @Transactional(readOnly = true)
    public VendorAccess forUsers(String ref, boolean write) {
        return resolve(ref, write ? "VENDOR_USER_MANAGE" : "VENDOR_VIEW", true);
    }

    @Override
    public Long requireNumericId(String ref) {
        try {
            return Long.valueOf(ref);
        } catch (NumberFormatException e) {
            throw new ResourceNotFoundException("VENDOR_NOT_FOUND", "Vendor not found.");
        }
    }

    private VendorAccess resolve(String ref, String staffAuthority, boolean ownerMustBeAdmin) {
        AuthenticatedUser me = SecurityUtils.requireCurrentUser();
        User user = userRepository.findById(me.userId())
                .orElseThrow(() -> new ForbiddenOperationException("ACCESS_DENIED", "Access denied."));
        Optional<VendorUser> membership = vendorUserRepository.findByUser_Id(user.getId());

        Long target;
        if ("me".equalsIgnoreCase(ref)) {
            if (membership.isEmpty()) {
                throw new ForbiddenOperationException("NOT_A_VENDOR_USER", "This account does not belong to a vendor agency.");
            }
            target = membership.get().getVendor().getId();
        } else {
            target = requireNumericId(ref);
        }

        if (membership.isPresent()) {
            VendorUser vu = membership.get();
            if (!vu.getVendor().getId().equals(target)) {
                throw new ForbiddenOperationException("ACCESS_DENIED", "You can only access your own agency.");
            }
            if (ownerMustBeAdmin && !vu.isVendorAdmin()) {
                throw new ForbiddenOperationException("VENDOR_ADMIN_REQUIRED", "Only your agency administrator can do this.");
            }
            return new VendorAccess(target, false, user.getId(), user.getEmail(), vu.isVendorAdmin());
        }
        if (user.getClientId() != null || !SecurityUtils.hasAuthority(staffAuthority)) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "You do not have permission to perform this action.");
        }
        return new VendorAccess(target, true, user.getId(), user.getEmail(), false);
    }
}
