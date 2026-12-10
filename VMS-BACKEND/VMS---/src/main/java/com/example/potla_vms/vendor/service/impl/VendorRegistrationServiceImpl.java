package com.example.potla_vms.vendor.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.example.potla_vms.auth.entity.Role;
import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.auth.repository.RoleRepository;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.config.AppProperties;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.storage.FileStorageService;
import com.example.potla_vms.common.storage.FileValidator;
import com.example.potla_vms.common.util.ClientInfo;
import com.example.potla_vms.common.util.TokenUtil;
import com.example.potla_vms.vendor.config.VendorSettings;
import com.example.potla_vms.vendor.dto.BankDetailsRequest;
import com.example.potla_vms.vendor.dto.VendorAdminRequest;
import com.example.potla_vms.vendor.dto.VendorProfileRequest;
import com.example.potla_vms.vendor.dto.VendorRegistrationConfigResponse;
import com.example.potla_vms.vendor.dto.VendorRegistrationRequest;
import com.example.potla_vms.vendor.dto.VendorRegistrationResponse;
import com.example.potla_vms.vendor.entity.DocumentReviewStatus;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorDocument;
import com.example.potla_vms.vendor.entity.VendorDocumentType;
import com.example.potla_vms.vendor.entity.VendorStatus;
import com.example.potla_vms.vendor.entity.VendorUser;
import com.example.potla_vms.vendor.mapper.VendorMapper;
import com.example.potla_vms.vendor.repository.VendorDocumentRepository;
import com.example.potla_vms.vendor.repository.VendorRepository;
import com.example.potla_vms.vendor.repository.VendorUserRepository;
import com.example.potla_vms.vendor.service.RequiredVendorDocumentPolicy;
import com.example.potla_vms.vendor.service.VendorNotifier;
import com.example.potla_vms.vendor.service.VendorRegistrationService;

@Service
public class VendorRegistrationServiceImpl implements VendorRegistrationService {

    static final int MAX_DOCUMENTS_PER_REGISTRATION = 10;

    private final VendorRepository vendorRepository;
    private final VendorDocumentRepository documentRepository;
    private final VendorUserRepository vendorUserRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService storage;
    private final RequiredVendorDocumentPolicy documentPolicy;
    private final VendorBankServiceImpl bankService;
    private final AuditLogService audit;
    private final VendorNotifier notifier;
    private final AppProperties props;
    private final VendorSettings settings;

    public VendorRegistrationServiceImpl(VendorRepository vendorRepository, VendorDocumentRepository documentRepository,
                                         VendorUserRepository vendorUserRepository, UserRepository userRepository,
                                         RoleRepository roleRepository, PasswordEncoder passwordEncoder,
                                         FileStorageService storage, RequiredVendorDocumentPolicy documentPolicy,
                                         VendorBankServiceImpl bankService, AuditLogService audit,
                                         VendorNotifier notifier, AppProperties props, VendorSettings settings) {
        this.vendorRepository = vendorRepository;
        this.documentRepository = documentRepository;
        this.vendorUserRepository = vendorUserRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.storage = storage;
        this.documentPolicy = documentPolicy;
        this.bankService = bankService;
        this.audit = audit;
        this.notifier = notifier;
        this.props = props;
        this.settings = settings;
    }

    @Override
    @Transactional
    public VendorRegistrationResponse register(VendorRegistrationRequest request, List<MultipartFile> files,
                                               List<String> documentTypes, ClientInfo clientInfo) {
        VendorProfileRequest agency = request.agency();
        VendorAdminRequest admin = request.admin();
        BankDetailsRequest bank = request.bank();

        // ---- field level business validation
        String email = admin.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("EMAIL_ALREADY_EXISTS", "An account with this email already exists.");
        }
        String pan = VendorMapper.cleanUpper(agency.panNumber());
        String gst = VendorMapper.cleanUpper(agency.gstNumber());
        String registration = VendorMapper.cleanUpper(agency.registrationNumber());
        if (pan == null && gst == null && registration == null) {
            throw new BusinessRuleException("COMPANY_IDENTIFIER_REQUIRED",
                    "Provide at least one of PAN, GSTIN or registration number.");
        }
        if (gst != null && vendorRepository.existsByGstNumber(gst)) {
            throw new DuplicateResourceException("VENDOR_ALREADY_REGISTERED", "An agency with this GSTIN is already registered.");
        }
        if (registration != null && vendorRepository.existsByRegistrationNumber(registration)) {
            throw new DuplicateResourceException("VENDOR_ALREADY_REGISTERED",
                    "An agency with this registration number is already registered.");
        }
        boolean hasBank = bank != null;
        if (hasBank && VendorMapper.clean(bank.accountNumber()) == null) {
            throw new BusinessRuleException("ACCOUNT_NUMBER_REQUIRED", "Enter the bank account number.");
        }

        // ---- documents: pairing, type, size, content and "applicable documents" validation
        List<MultipartFile> uploads = files == null ? List.of() : files;
        List<String> typeNames = documentTypes == null ? List.of() : documentTypes;
        if (uploads.size() != typeNames.size()) {
            throw new BusinessRuleException("DOCUMENT_TYPE_MISMATCH", "Each uploaded file needs a document type.");
        }
        if (uploads.size() > MAX_DOCUMENTS_PER_REGISTRATION) {
            throw new BusinessRuleException("TOO_MANY_DOCUMENTS",
                    "You can upload at most " + MAX_DOCUMENTS_PER_REGISTRATION + " documents at registration.");
        }
        List<VendorDocumentType> types = new ArrayList<>();
        for (String name : typeNames) {
            types.add(parseType(name));
        }
        List<VendorDocumentType> missing = documentPolicy.missingFrom(pan, gst, hasBank, new HashSet<>(types));
        if (!missing.isEmpty()) {
            throw new BusinessRuleException("REQUIRED_DOCUMENTS_MISSING",
                    "Please upload the required documents: " + RequiredVendorDocumentPolicy.names(missing) + ".");
        }
        long maxBytes = props.storage().maxFileSizeMb() * 1024L * 1024L;
        List<FileValidator.ValidatedFile> validated = new ArrayList<>();
        for (MultipartFile file : uploads) {
            validated.add(FileValidator.validate(file, maxBytes));
        }

        // ---- create the vendor (PENDING), its administrator account and the mapping
        Instant now = Instant.now();
        Vendor vendor = new Vendor();
        vendor.setAgencyName(agency.agencyName().trim());
        vendor.setRegistrationNumber(registration);
        vendor.setPanNumber(pan);
        vendor.setGstNumber(gst);
        vendor.setWebsite(VendorMapper.clean(agency.website()));
        vendor.setDescription(VendorMapper.clean(agency.description()));
        vendor.setAddressLine1(agency.addressLine1().trim());
        vendor.setAddressLine2(VendorMapper.clean(agency.addressLine2()));
        vendor.setCity(agency.city().trim());
        vendor.setState(VendorMapper.clean(agency.state()));
        vendor.setPostalCode(VendorMapper.clean(agency.postalCode()));
        vendor.setCountry(agency.country().trim());
        vendor.setContactName(agency.contactName().trim());
        vendor.setContactEmail(agency.contactEmail().trim().toLowerCase());
        vendor.setContactPhone(agency.contactPhone().trim());
        vendor.setStatus(VendorStatus.PENDING);
        vendor.setStatusChangedAt(now);
        vendor.setSubmittedAt(now);
        vendor = vendorRepository.save(vendor);

        Role vendorRole = roleRepository.findByName(RoleNames.VENDOR)
                .orElseThrow(() -> new IllegalStateException("VENDOR role is missing; check Flyway migrations"));
        User user = new User();
        user.setEmail(email);
        user.setFullName(admin.fullName().trim());
        user.setPhone(VendorMapper.clean(admin.phone()));
        user.setRole(vendorRole);
        user.setStatus(UserStatus.ACTIVE);
        user.setPasswordHash(passwordEncoder.encode(admin.password()));
        user.setPasswordChangedAt(now);
        user.setMustChangePassword(false);
        user = userRepository.save(user);

        VendorUser mapping = new VendorUser();
        mapping.setVendor(vendor);
        mapping.setUser(user);
        mapping.setVendorAdmin(true);
        mapping.setCreatedAt(now);
        vendorUserRepository.save(mapping);

        if (hasBank) {
            bankService.store(vendor, bank);
        }

        // ---- store the documents; remove already stored files if anything fails
        List<String> storedKeys = new ArrayList<>();
        try {
            for (int i = 0; i < uploads.size(); i++) {
                MultipartFile file = uploads.get(i);
                FileValidator.ValidatedFile info = validated.get(i);
                String key = storage.store(file, "vendors/" + vendor.getId(), info.extension());
                storedKeys.add(key);
                documentRepository.save(newDocument(vendor, types.get(i), info, key, file, now, user.getId()));
            }
        } catch (RuntimeException e) {
            storedKeys.forEach(storage::delete);
            throw e;
        }

        audit.recordAs(user.getId(), email, "VENDOR", vendor.getId(), "REGISTERED", null, VendorStatus.PENDING.name(), null);
        notifier.staff("VENDOR_REGISTERED", "New vendor registration",
                vendor.getAgencyName() + " has registered and is waiting for review.", "/vendors/" + vendor.getId());
        notifier.email(email, admin.fullName().trim(), "VMS - we received your registration",
                "Thank you for registering " + vendor.getAgencyName() + ". Our team will verify your details and documents and "
                        + "you will be notified by email once the review is complete. You can already sign in to follow the status.");
        return new VendorRegistrationResponse(vendor.getId(), vendor.getAgencyName(), vendor.getStatus().name());
    }

    @Override
    public VendorRegistrationConfigResponse config() {
        Map<String, String> conditional = new LinkedHashMap<>();
        conditional.put("panNumber", VendorDocumentType.PAN_CARD.name());
        conditional.put("gstNumber", VendorDocumentType.GST_CERTIFICATE.name());
        conditional.put("bank", VendorDocumentType.BANK_PROOF.name());
        return new VendorRegistrationConfigResponse(
                documentPolicy.baseRequired().stream().map(Enum::name).toList(), conditional,
                Arrays.stream(VendorDocumentType.values()).map(Enum::name).toList(),
                props.storage().maxFileSizeMb(), FileValidator.ALLOWED_EXTENSIONS, settings.allowResubmission());
    }

    static VendorDocument newDocument(Vendor vendor, VendorDocumentType type, FileValidator.ValidatedFile info,
                                      String key, MultipartFile file, Instant now, Long uploadedBy) {
        VendorDocument d = new VendorDocument();
        d.setVendor(vendor);
        d.setDocumentType(type);
        d.setFileName(info.safeFileName());
        d.setStorageKey(key);
        d.setContentType(info.contentType());
        d.setSizeBytes(file.getSize());
        try {
            d.setChecksum(TokenUtil.sha256(file.getBytes()));
        } catch (java.io.IOException e) {
            throw new BusinessRuleException("FILE_UNREADABLE", "The file could not be read.");
        }
        d.setReviewStatus(DocumentReviewStatus.PENDING);
        d.setUploadedAt(now);
        d.setUploadedBy(uploadedBy);
        return d;
    }

    static VendorDocumentType parseType(String name) {
        try {
            return VendorDocumentType.valueOf(name == null ? "" : name.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException("INVALID_DOCUMENT_TYPE", "Unknown document type: " + name);
        }
    }
}
