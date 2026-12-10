package com.example.potla_vms.vendor.service;

import com.example.potla_vms.vendor.dto.BankDetailsRequest;
import com.example.potla_vms.vendor.dto.BankDetailsResponse;
import com.example.potla_vms.vendor.dto.RevealedBankDetailsResponse;

public interface VendorBankService {

    /** Masked view: the account number is never returned in full here. */
    BankDetailsResponse get(VendorAccess access);

    BankDetailsResponse save(VendorAccess access, BankDetailsRequest request);

    /** Full account number for authorized staff (VENDOR_BANK_REVEAL); every call is audited. */
    RevealedBankDetailsResponse reveal(Long vendorId);
}
