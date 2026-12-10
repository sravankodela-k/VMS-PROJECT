package com.example.potla_vms.vendor.service;

import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorStatus;

/**
 * Who is acting on which vendor: VMS staff (permission-checked) or a user of that same agency ("Vendor: own profile").
 * Created only by {@link VendorAccessService}.
 */
public record VendorAccess(Long vendorId, boolean staff, Long userId, String email, boolean vendorAdmin) {

    /** An agency's own users cannot change anything while the agency is suspended or blacklisted. */
    public void assertCanModify(Vendor vendor) {
        if (!staff && (vendor.getStatus() == VendorStatus.SUSPENDED || vendor.getStatus() == VendorStatus.BLACKLISTED)) {
            throw new BusinessRuleException("VENDOR_NOT_ACTIVE", "Your agency is not active. Please contact the VMS team.");
        }
    }
}
