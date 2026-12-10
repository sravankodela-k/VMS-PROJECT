package com.example.potla_vms.vendor.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.auth.service.SessionService;
import com.example.potla_vms.common.audit.AuditLogResponse;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.common.security.SecurityUtils;
import com.example.potla_vms.vendor.config.VendorSettings;
import com.example.potla_vms.vendor.dto.VendorDirectoryResponse;
import com.example.potla_vms.vendor.dto.VendorProfileRequest;
import com.example.potla_vms.vendor.dto.VendorResponse;
import com.example.potla_vms.vendor.dto.VendorSummaryResponse;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorDocumentType;
import com.example.potla_vms.vendor.entity.VendorStatus;
import com.example.potla_vms.vendor.entity.VendorTier;
import com.example.potla_vms.vendor.mapper.VendorMapper;
import com.example.potla_vms.vendor.repository.VendorRepository;
import com.example.potla_vms.vendor.repository.VendorUserRepository;
import com.example.potla_vms.vendor.service.RequiredVendorDocumentPolicy;
import com.example.potla_vms.vendor.service.VendorAccess;
import com.example.potla_vms.vendor.service.VendorNotifier;
import com.example.potla_vms.vendor.service.VendorService;

import jakarta.persistence.criteria.Predicate;

@Service
public class VendorServiceImpl implements VendorService {

    static final String ENTITY = "VENDOR";
    private static final Set<String> HISTORY_ACTIONS = Set.of("REGISTERED", "APPROVED", "REJECTED", "SUSPENDED",
            "REACTIVATED", "BLACKLISTED", "BLACKLIST_LIFTED", "TIER_ASSIGNED", "TIER_CHANGED", "RESUBMITTED");

    private final VendorRepository vendorRepository;
    private final VendorUserRepository vendorUserRepository;
    private final SessionService sessionService;
    private final AuditLogService audit;
    private final VendorNotifier notifier;
    private final RequiredVendorDocumentPolicy documentPolicy;
    private final VendorSettings settings;

    public VendorServiceImpl(VendorRepository vendorRepository, VendorUserRepository vendorUserRepository,
                             SessionService sessionService, AuditLogService audit, VendorNotifier notifier,
                             RequiredVendorDocumentPolicy documentPolicy, VendorSettings settings) {
        this.vendorRepository = vendorRepository;
        this.vendorUserRepository = vendorUserRepository;
        this.sessionService = sessionService;
        this.audit = audit;
        this.notifier = notifier;
        this.documentPolicy = documentPolicy;
        this.settings = settings;
    }

    // ------------------------------------------------------------------ queries

    @Override
    @Transactional(readOnly = true)
    public PageResponse<VendorSummaryResponse> search(String query, String status, String tier, Pageable pageable) {
        final VendorStatus statusFilter = parseStatus(status);
        final VendorTier tierFilter = parseTier(tier);
        Specification<Vendor> spec = (root, q, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                String like = "%" + query.trim().toLowerCase() + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("agencyName")), like),
                        cb.like(cb.lower(root.get("city")), like),
                        cb.like(cb.lower(root.get("contactName")), like),
                        cb.like(cb.lower(root.get("contactEmail")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("panNumber"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("gstNumber"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("registrationNumber"), "")), like)));
            }
            if (statusFilter != null) {
                p.add(cb.equal(root.get("status"), statusFilter));
            }
            if (tierFilter != null) {
                p.add(cb.equal(root.get("tier"), tierFilter));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return PageResponse.of(vendorRepository.findAll(spec, pageable).map(VendorMapper::toSummary));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<VendorDirectoryResponse> approvedDirectory(String query, Pageable pageable) {
        Specification<Vendor> spec = (root, q, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("status"), VendorStatus.APPROVED));
            if (query != null && !query.isBlank()) {
                String like = "%" + query.trim().toLowerCase() + "%";
                p.add(cb.or(cb.like(cb.lower(root.get("agencyName")), like), cb.like(cb.lower(root.get("city")), like)));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return PageResponse.of(vendorRepository.findAll(spec, pageable).map(VendorMapper::toDirectory));
    }

    @Override
    @Transactional(readOnly = true)
    public VendorResponse get(VendorAccess access) {
        return toResponse(find(access.vendorId()), access);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLogResponse> statusHistory(VendorAccess access) {
        find(access.vendorId());
        return audit.history(ENTITY, access.vendorId()).stream()
                .filter(h -> HISTORY_ACTIONS.contains(h.action()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isApprovedAndActive(Long vendorId) {
        return vendorId != null && vendorRepository.existsByIdAndStatus(vendorId, VendorStatus.APPROVED);
    }

    // ------------------------------------------------------------------ profile

    @Override
    @Transactional
    public VendorResponse updateProfile(VendorAccess access, VendorProfileRequest request) {
        Vendor vendor = find(access.vendorId());
        access.assertCanModify(vendor);

        String agencyName = request.agencyName().trim();
        String pan = VendorMapper.cleanUpper(request.panNumber());
        String gst = VendorMapper.cleanUpper(request.gstNumber());
        String registration = VendorMapper.cleanUpper(request.registrationNumber());

        if (!access.staff() && vendor.getStatus() == VendorStatus.APPROVED
                && kycChanged(vendor, agencyName, pan, gst, registration)) {
            throw new BusinessRuleException("KYC_FIELDS_LOCKED",
                    "Agency name and tax identifiers cannot be changed after approval. Contact the VMS team to request a change.");
        }
        if (pan == null && gst == null && registration == null) {
            throw new BusinessRuleException("COMPANY_IDENTIFIER_REQUIRED",
                    "Provide at least one of PAN, GSTIN or registration number.");
        }
        if (gst != null && vendorRepository.existsByGstNumberAndIdNot(gst, vendor.getId())) {
            throw new DuplicateResourceException("VENDOR_ALREADY_REGISTERED", "Another agency already uses this GSTIN.");
        }
        if (registration != null && vendorRepository.existsByRegistrationNumberAndIdNot(registration, vendor.getId())) {
            throw new DuplicateResourceException("VENDOR_ALREADY_REGISTERED", "Another agency already uses this registration number.");
        }

        vendor.setAgencyName(agencyName);
        vendor.setPanNumber(pan);
        vendor.setGstNumber(gst);
        vendor.setRegistrationNumber(registration);
        vendor.setWebsite(VendorMapper.clean(request.website()));
        vendor.setDescription(VendorMapper.clean(request.description()));
        vendor.setAddressLine1(request.addressLine1().trim());
        vendor.setAddressLine2(VendorMapper.clean(request.addressLine2()));
        vendor.setCity(request.city().trim());
        vendor.setState(VendorMapper.clean(request.state()));
        vendor.setPostalCode(VendorMapper.clean(request.postalCode()));
        vendor.setCountry(request.country().trim());
        vendor.setContactName(request.contactName().trim());
        vendor.setContactEmail(request.contactEmail().trim().toLowerCase());
        vendor.setContactPhone(request.contactPhone().trim());
        vendorRepository.save(vendor);

        audit.record(ENTITY, vendor.getId(), "PROFILE_UPDATED", null, null, access.staff() ? "Updated by VMS staff" : null);
        return toResponse(vendor, access);
    }

    private boolean kycChanged(Vendor v, String name, String pan, String gst, String registration) {
        return !v.getAgencyName().equals(name) || !Objects.equals(v.getPanNumber(), pan)
                || !Objects.equals(v.getGstNumber(), gst) || !Objects.equals(v.getRegistrationNumber(), registration);
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    @Transactional
    public VendorResponse approve(Long vendorId, VendorTier tier) {
        Vendor vendor = find(vendorId);
        requireStatus(vendor, VendorStatus.PENDING, "Only a pending registration can be approved.");
        List<VendorDocumentType> missing = documentPolicy.missingFor(vendor);
        if (!missing.isEmpty()) {
            throw new BusinessRuleException("REQUIRED_DOCUMENTS_MISSING",
                    "Cannot approve: required documents are missing or rejected: " + RequiredVendorDocumentPolicy.names(missing) + ".");
        }
        transition(vendor, VendorStatus.APPROVED, null, "APPROVED", true);
        vendor.setTier(tier);
        vendor.setTierChangedAt(Instant.now());
        vendorRepository.save(vendor);
        audit.record(ENTITY, vendorId, "TIER_ASSIGNED", null, tier.name(), "Empanelment tier assigned at approval");

        notifier.inApp(vendorId, "VENDOR_APPROVED", "Your agency has been approved",
                vendor.getAgencyName() + " is approved and empanelled as " + tier.name() + " tier.", "/agency");
        notifier.emailContact(vendor, "VMS - your agency has been approved",
                "Good news: " + vendor.getAgencyName() + " has been verified and empanelled (" + tier.name()
                        + " tier). You can now sign in and accept allocations when they are assigned to you.");
        return toResponse(vendor, null);
    }

    @Override
    @Transactional
    public VendorResponse reject(Long vendorId, String reason) {
        Vendor vendor = find(vendorId);
        requireStatus(vendor, VendorStatus.PENDING, "Only a pending registration can be rejected.");
        transition(vendor, VendorStatus.REJECTED, reason.trim(), "REJECTED", true);

        String hint = settings.allowResubmission()
                ? " Please correct the details, upload the requested documents and resubmit for review." : "";
        notifier.inApp(vendorId, "VENDOR_REJECTED", "Your registration was rejected", "Reason: " + reason.trim() + hint, "/agency");
        notifier.emailContact(vendor, "VMS - your registration needs attention",
                "Your registration for " + vendor.getAgencyName() + " could not be approved.\n\nReason: " + reason.trim() + "\n\n" + hint.trim());
        return toResponse(vendor, null);
    }

    @Override
    @Transactional
    public VendorResponse suspend(Long vendorId, String reason) {
        Vendor vendor = find(vendorId);
        requireStatus(vendor, VendorStatus.APPROVED, "Only an approved vendor can be suspended.");
        transition(vendor, VendorStatus.SUSPENDED, reason.trim(), "SUSPENDED", false);
        signOutAllUsers(vendorId, "VENDOR_SUSPENDED");
        notifier.emailContact(vendor, "VMS - your agency account is suspended",
                "The account of " + vendor.getAgencyName() + " has been suspended.\n\nReason: " + reason.trim()
                        + "\n\nPlease contact the VMS team to resolve this.");
        return toResponse(vendor, null);
    }

    @Override
    @Transactional
    public VendorResponse activate(Long vendorId) {
        Vendor vendor = find(vendorId);
        requireStatus(vendor, VendorStatus.SUSPENDED, "Only a suspended vendor can be reactivated.");
        transition(vendor, VendorStatus.APPROVED, null, "REACTIVATED", false);
        notifier.inApp(vendorId, "VENDOR_REACTIVATED", "Your agency account is active again",
                vendor.getAgencyName() + " has been reactivated.", "/agency");
        notifier.emailContact(vendor, "VMS - your agency account is active again",
                "The account of " + vendor.getAgencyName() + " has been reactivated. You can sign in again.");
        return toResponse(vendor, null);
    }

    @Override
    @Transactional
    public VendorResponse blacklist(Long vendorId, String reason) {
        Vendor vendor = find(vendorId);
        if (vendor.getStatus() == VendorStatus.BLACKLISTED) {
            throw new BusinessRuleException("INVALID_STATUS_TRANSITION", "This vendor is already blacklisted.");
        }
        transition(vendor, VendorStatus.BLACKLISTED, reason.trim(), "BLACKLISTED", false);
        signOutAllUsers(vendorId, "VENDOR_BLACKLISTED");
        notifier.emailContact(vendor, "VMS - your agency has been blacklisted",
                "The agency " + vendor.getAgencyName() + " has been blacklisted.\n\nReason: " + reason.trim());
        return toResponse(vendor, null);
    }

    @Override
    @Transactional
    public VendorResponse liftBlacklist(Long vendorId, String reason) {
        Vendor vendor = find(vendorId);
        requireStatus(vendor, VendorStatus.BLACKLISTED, "Only a blacklisted vendor can be removed from the blacklist.");
        transition(vendor, VendorStatus.SUSPENDED, reason.trim(), "BLACKLIST_LIFTED", false);
        notifier.emailContact(vendor, "VMS - blacklist lifted",
                "The blacklist on " + vendor.getAgencyName() + " has been lifted. The account stays suspended until the VMS team reactivates it.");
        return toResponse(vendor, null);
    }

    @Override
    @Transactional
    public VendorResponse changeTier(Long vendorId, VendorTier tier, String reason) {
        Vendor vendor = find(vendorId);
        if (vendor.getStatus() != VendorStatus.APPROVED && vendor.getStatus() != VendorStatus.SUSPENDED) {
            throw new BusinessRuleException("INVALID_STATUS_TRANSITION",
                    "The tier can only be changed for approved or suspended vendors. Current status: " + vendor.getStatus().name() + ".");
        }
        if (vendor.getTier() == tier) {
            throw new BusinessRuleException("TIER_UNCHANGED", "The vendor is already in the " + tier.name() + " tier.");
        }
        VendorTier previous = vendor.getTier();
        vendor.setTier(tier);
        vendor.setTierChangedAt(Instant.now());
        vendorRepository.save(vendor);
        audit.record(ENTITY, vendorId, "TIER_CHANGED", previous != null ? previous.name() : null, tier.name(), reason.trim());

        notifier.inApp(vendorId, "VENDOR_TIER_CHANGED", "Your empanelment tier changed",
                "Your tier is now " + tier.name() + ".", "/agency");
        return toResponse(vendor, null);
    }

    @Override
    @Transactional
    public VendorResponse resubmit(VendorAccess access) {
        if (access.staff()) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "Only the vendor agency can resubmit its registration.");
        }
        Vendor vendor = find(access.vendorId());
        if (!settings.allowResubmission()) {
            throw new BusinessRuleException("RESUBMISSION_NOT_ALLOWED", "Resubmission is not allowed. Contact the VMS team.");
        }
        requireStatus(vendor, VendorStatus.REJECTED, "Only a rejected registration can be resubmitted.");
        List<VendorDocumentType> missing = documentPolicy.missingFor(vendor);
        if (!missing.isEmpty()) {
            throw new BusinessRuleException("REQUIRED_DOCUMENTS_MISSING",
                    "Upload the required documents before resubmitting: " + RequiredVendorDocumentPolicy.names(missing) + ".");
        }
        Instant now = Instant.now();
        vendor.setStatus(VendorStatus.PENDING);
        vendor.setStatusReason(null);
        vendor.setStatusChangedAt(now);
        vendor.setSubmittedAt(now);
        vendor.setReviewedAt(null);
        vendor.setReviewedBy(null);
        vendor.setResubmissionCount(vendor.getResubmissionCount() + 1);
        vendorRepository.save(vendor);
        audit.record(ENTITY, vendor.getId(), "RESUBMITTED", VendorStatus.REJECTED.name(), VendorStatus.PENDING.name(), null);

        notifier.staff("VENDOR_RESUBMITTED", "Vendor resubmitted for review",
                vendor.getAgencyName() + " corrected its registration and is waiting for review.", "/vendors/" + vendor.getId());
        return toResponse(vendor, access);
    }

    // ------------------------------------------------------------------ helpers

    private void transition(Vendor vendor, VendorStatus target, String reason, String action, boolean review) {
        VendorStatus previous = vendor.getStatus();
        Instant now = Instant.now();
        vendor.setStatus(target);
        vendor.setStatusReason(reason);
        vendor.setStatusChangedAt(now);
        if (review) {
            vendor.setReviewedAt(now);
            vendor.setReviewedBy(SecurityUtils.currentUser().map(u -> u.userId()).orElse(null));
        }
        vendorRepository.save(vendor);
        audit.record(ENTITY, vendor.getId(), action, previous.name(), target.name(), reason);
    }

    private void signOutAllUsers(Long vendorId, String reason) {
        vendorUserRepository.findByVendor_IdOrderByUser_FullNameAsc(vendorId)
                .forEach(vu -> sessionService.revokeAllForUser(vu.getUser().getId(), reason, null));
    }

    private void requireStatus(Vendor vendor, VendorStatus expected, String message) {
        if (vendor.getStatus() != expected) {
            throw new BusinessRuleException("INVALID_STATUS_TRANSITION",
                    message + " Current status: " + vendor.getStatus().name() + ".");
        }
    }

    private VendorResponse toResponse(Vendor vendor, VendorAccess access) {
        List<VendorDocumentType> required = documentPolicy.requiredFor(vendor);
        List<VendorDocumentType> missing = documentPolicy.missingFor(vendor);
        boolean canResubmit = vendor.getStatus() == VendorStatus.REJECTED && settings.allowResubmission() && missing.isEmpty();
        boolean vendorAdmin = access != null && !access.staff() && access.vendorAdmin();
        return VendorMapper.toResponse(vendor, required.stream().map(Enum::name).toList(),
                missing.stream().map(Enum::name).toList(), canResubmit, vendorAdmin);
    }

    private Vendor find(Long id) {
        return vendorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("VENDOR_NOT_FOUND", "Vendor not found."));
    }

    private static VendorStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return VendorStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException("INVALID_STATUS_FILTER",
                    "Status must be PENDING, APPROVED, REJECTED, SUSPENDED or BLACKLISTED.");
        }
    }

    private static VendorTier parseTier(String tier) {
        if (tier == null || tier.isBlank()) {
            return null;
        }
        try {
            return VendorTier.valueOf(tier.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException("INVALID_TIER_FILTER", "Tier must be GOLD, SILVER or BRONZE.");
        }
    }
}
