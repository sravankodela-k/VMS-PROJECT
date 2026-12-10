package com.example.potla_vms.vendor.service;

public interface VendorAccessService {

    /** Read: staff with VENDOR_VIEW, or any user of that vendor. {@code ref} is a vendor id or "me". */
    VendorAccess forRead(String ref);

    /** Write: staff with VENDOR_UPDATE, or the agency administrator of that vendor. */
    VendorAccess forWrite(String ref);

    /** User management: staff with VENDOR_USER_MANAGE (VENDOR_VIEW to read), or the agency administrator. */
    VendorAccess forUsers(String ref, boolean write);

    Long requireNumericId(String ref);
}
