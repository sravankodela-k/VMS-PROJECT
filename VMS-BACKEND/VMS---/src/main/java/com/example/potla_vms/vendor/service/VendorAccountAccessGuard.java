package com.example.potla_vms.vendor.service;

import org.springframework.stereotype.Component;

import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.service.AccountAccessGuard;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorStatus;
import com.example.potla_vms.vendor.repository.VendorUserRepository;

/**
 * Users of a suspended or blacklisted vendor cannot sign in. Users of PENDING or REJECTED vendors can, so they can follow
 * the registration, upload documents and resubmit.
 */
@Component
public class VendorAccountAccessGuard implements AccountAccessGuard {

    private final VendorUserRepository vendorUserRepository;

    public VendorAccountAccessGuard(VendorUserRepository vendorUserRepository) {
        this.vendorUserRepository = vendorUserRepository;
    }

    @Override
    public void assertCanSignIn(User user) {
        vendorUserRepository.findByUser_Id(user.getId()).ifPresent(vu -> {
            Vendor vendor = vu.getVendor();
            if (vendor.getStatus() == VendorStatus.BLACKLISTED) {
                throw new ForbiddenOperationException("VENDOR_BLACKLISTED",
                        "Your agency has been blacklisted. Please contact the VMS team.");
            }
            if (vendor.getStatus() == VendorStatus.SUSPENDED) {
                throw new ForbiddenOperationException("VENDOR_SUSPENDED",
                        "Your agency's account is suspended. Please contact the VMS team.");
            }
        });
    }
}
