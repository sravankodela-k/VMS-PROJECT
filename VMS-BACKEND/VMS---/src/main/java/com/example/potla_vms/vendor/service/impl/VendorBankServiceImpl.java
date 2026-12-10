package com.example.potla_vms.vendor.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.security.DataEncryptionService;
import com.example.potla_vms.vendor.dto.BankDetailsRequest;
import com.example.potla_vms.vendor.dto.BankDetailsResponse;
import com.example.potla_vms.vendor.dto.RevealedBankDetailsResponse;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorBankDetails;
import com.example.potla_vms.vendor.entity.VendorStatus;
import com.example.potla_vms.vendor.mapper.VendorMapper;
import com.example.potla_vms.vendor.repository.VendorBankDetailsRepository;
import com.example.potla_vms.vendor.repository.VendorRepository;
import com.example.potla_vms.vendor.service.VendorAccess;
import com.example.potla_vms.vendor.service.VendorBankService;
import com.example.potla_vms.vendor.service.VendorNotifier;

/**
 * Bank-detail management. The account number is encrypted at rest, masked in every normal response, and only revealed to
 * staff holding VENDOR_BANK_REVEAL through an audited call. The number is never written to logs or the audit trail.
 */
@Service
public class VendorBankServiceImpl implements VendorBankService {

    private static final String ENTITY = "VENDOR";

    private final VendorRepository vendorRepository;
    private final VendorBankDetailsRepository bankRepository;
    private final DataEncryptionService encryption;
    private final AuditLogService audit;
    private final VendorNotifier notifier;

    public VendorBankServiceImpl(VendorRepository vendorRepository, VendorBankDetailsRepository bankRepository,
                                 DataEncryptionService encryption, AuditLogService audit, VendorNotifier notifier) {
        this.vendorRepository = vendorRepository;
        this.bankRepository = bankRepository;
        this.encryption = encryption;
        this.audit = audit;
        this.notifier = notifier;
    }

    @Override
    @Transactional(readOnly = true)
    public BankDetailsResponse get(VendorAccess access) {
        findVendor(access.vendorId());
        return bankRepository.findByVendor_Id(access.vendorId()).map(VendorMapper::toBank)
                .orElseGet(() -> new BankDetailsResponse(false, null, null, null, null, null, null, null));
    }

    @Override
    @Transactional
    public BankDetailsResponse save(VendorAccess access, BankDetailsRequest request) {
        Vendor vendor = findVendor(access.vendorId());
        access.assertCanModify(vendor);
        boolean existed = bankRepository.existsByVendor_Id(vendor.getId());
        boolean numberChanged = VendorMapper.clean(request.accountNumber()) != null;
        VendorBankDetails saved = store(vendor, request);

        audit.record(ENTITY, vendor.getId(), "BANK_DETAILS_UPDATED", null, null,
                numberChanged ? "Account number and details updated" : "Details updated");
        if (!access.staff() && existed && vendor.getStatus() == VendorStatus.APPROVED) {
            notifier.staff("VENDOR_BANK_CHANGED", "Vendor bank details changed",
                    vendor.getAgencyName() + " changed its bank details. Please verify the bank proof.", "/vendors/" + vendor.getId());
        }
        return VendorMapper.toBank(saved);
    }

    /** Creates or updates the bank record (also used by registration). Blank accountNumber keeps the stored one. */
    @Transactional
    public VendorBankDetails store(Vendor vendor, BankDetailsRequest request) {
        VendorBankDetails details = bankRepository.findByVendor_Id(vendor.getId()).orElse(null);
        String number = VendorMapper.clean(request.accountNumber());
        if (details == null) {
            if (number == null) {
                throw new BusinessRuleException("ACCOUNT_NUMBER_REQUIRED", "Enter the bank account number.");
            }
            details = new VendorBankDetails();
            details.setVendor(vendor);
        }
        details.setAccountHolderName(request.accountHolderName().trim());
        details.setBankName(request.bankName().trim());
        details.setBranchName(VendorMapper.clean(request.branchName()));
        details.setIfscCode(request.ifscCode().trim().toUpperCase());
        details.setAccountType(request.accountType());
        if (number != null) {
            details.setAccountNumberEncrypted(encryption.encrypt(number));
            details.setAccountLast4(number.substring(number.length() - 4));
        }
        return bankRepository.save(details);
    }

    @Override
    @Transactional
    public RevealedBankDetailsResponse reveal(Long vendorId) {
        findVendor(vendorId);
        VendorBankDetails b = bankRepository.findByVendor_Id(vendorId)
                .orElseThrow(() -> new ResourceNotFoundException("BANK_DETAILS_NOT_FOUND", "No bank details on file."));
        String number = encryption.decrypt(b.getAccountNumberEncrypted());
        audit.record(ENTITY, vendorId, "BANK_DETAILS_REVEALED", null, null, "Full account number viewed");
        return new RevealedBankDetailsResponse(b.getAccountHolderName(), b.getBankName(), b.getBranchName(), number,
                b.getIfscCode(), b.getAccountType().name());
    }

    private Vendor findVendor(Long id) {
        return vendorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("VENDOR_NOT_FOUND", "Vendor not found."));
    }
}
