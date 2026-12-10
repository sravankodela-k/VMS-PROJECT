package com.example.potla_vms.vendor.service.impl;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.vendor.dto.AgreementRequest;
import com.example.potla_vms.vendor.dto.AgreementResponse;
import com.example.potla_vms.vendor.entity.AgreementStatus;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorAgreement;
import com.example.potla_vms.vendor.mapper.VendorMapper;
import com.example.potla_vms.vendor.repository.VendorAgreementRepository;
import com.example.potla_vms.vendor.repository.VendorRepository;
import com.example.potla_vms.vendor.service.VendorAccess;
import com.example.potla_vms.vendor.service.VendorAgreementService;

/** Agreements are managed by VMS staff (VENDOR_AGREEMENT_MANAGE); the vendor can view its own. */
@Service
public class VendorAgreementServiceImpl implements VendorAgreementService {

    private static final String ENTITY = "VENDOR";

    private final VendorRepository vendorRepository;
    private final VendorAgreementRepository agreementRepository;
    private final AuditLogService audit;

    public VendorAgreementServiceImpl(VendorRepository vendorRepository, VendorAgreementRepository agreementRepository,
                                      AuditLogService audit) {
        this.vendorRepository = vendorRepository;
        this.agreementRepository = agreementRepository;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AgreementResponse> list(VendorAccess access) {
        findVendor(access.vendorId());
        return agreementRepository.findByVendor_IdOrderByEffectiveDateDescIdDesc(access.vendorId()).stream()
                .map(VendorMapper::toAgreement).toList();
    }

    @Override
    @Transactional
    public AgreementResponse create(Long vendorId, AgreementRequest request) {
        Vendor vendor = findVendor(vendorId);
        validate(request);
        String number = request.agreementNumber().trim().toUpperCase();
        if (agreementRepository.existsByAgreementNumberIgnoreCase(number)) {
            throw new DuplicateResourceException("AGREEMENT_NUMBER_EXISTS", "An agreement with this number already exists.");
        }
        VendorAgreement agreement = new VendorAgreement();
        agreement.setVendor(vendor);
        apply(agreement, request, number);
        agreement = agreementRepository.save(agreement);
        audit.record(ENTITY, vendorId, "AGREEMENT_ADDED", null, number, agreement.getTitle());
        return VendorMapper.toAgreement(agreement);
    }

    @Override
    @Transactional
    public AgreementResponse update(Long vendorId, Long agreementId, AgreementRequest request) {
        findVendor(vendorId);
        VendorAgreement agreement = findAgreement(vendorId, agreementId);
        if (agreement.getStatus() == AgreementStatus.TERMINATED) {
            throw new BusinessRuleException("AGREEMENT_TERMINATED", "A terminated agreement cannot be edited.");
        }
        validate(request);
        String number = request.agreementNumber().trim().toUpperCase();
        if (agreementRepository.existsByAgreementNumberIgnoreCaseAndIdNot(number, agreementId)) {
            throw new DuplicateResourceException("AGREEMENT_NUMBER_EXISTS", "An agreement with this number already exists.");
        }
        apply(agreement, request, number);
        agreementRepository.save(agreement);
        audit.record(ENTITY, vendorId, "AGREEMENT_UPDATED", null, number, agreement.getTitle());
        return VendorMapper.toAgreement(agreement);
    }

    @Override
    @Transactional
    public AgreementResponse terminate(Long vendorId, Long agreementId, String reason) {
        findVendor(vendorId);
        VendorAgreement agreement = findAgreement(vendorId, agreementId);
        if (agreement.getStatus() == AgreementStatus.TERMINATED) {
            throw new BusinessRuleException("AGREEMENT_TERMINATED", "This agreement is already terminated.");
        }
        agreement.setStatus(AgreementStatus.TERMINATED);
        agreement.setTerminationReason(reason.trim());
        agreement.setTerminatedAt(Instant.now());
        agreementRepository.save(agreement);
        audit.record(ENTITY, vendorId, "AGREEMENT_TERMINATED", AgreementStatus.ACTIVE.name(), agreement.getAgreementNumber(), reason.trim());
        return VendorMapper.toAgreement(agreement);
    }

    private void validate(AgreementRequest request) {
        if (request.expiryDate() != null && request.expiryDate().isBefore(request.effectiveDate())) {
            throw new BusinessRuleException("INVALID_AGREEMENT_DATES", "The expiry date cannot be before the effective date.");
        }
    }

    private void apply(VendorAgreement a, AgreementRequest r, String number) {
        a.setAgreementNumber(number);
        a.setTitle(r.title().trim());
        a.setEffectiveDate(r.effectiveDate());
        a.setExpiryDate(r.expiryDate());
        a.setReplacementGuaranteeDays(r.replacementGuaranteeDays());
        a.setNotes(VendorMapper.clean(r.notes()));
    }

    private Vendor findVendor(Long id) {
        return vendorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("VENDOR_NOT_FOUND", "Vendor not found."));
    }

    private VendorAgreement findAgreement(Long vendorId, Long agreementId) {
        return agreementRepository.findByIdAndVendor_Id(agreementId, vendorId)
                .orElseThrow(() -> new ResourceNotFoundException("AGREEMENT_NOT_FOUND", "Agreement not found."));
    }
}
