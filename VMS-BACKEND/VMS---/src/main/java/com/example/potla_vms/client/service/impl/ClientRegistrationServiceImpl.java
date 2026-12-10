package com.example.potla_vms.client.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
import com.example.potla_vms.client.dto.ClientAdminRequest;
import com.example.potla_vms.client.dto.ClientProfileRequest;
import com.example.potla_vms.client.dto.ClientRegistrationRequest;
import com.example.potla_vms.client.dto.RegistrationConfigResponse;
import com.example.potla_vms.client.dto.RegistrationResponse;
import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.entity.ClientContact;
import com.example.potla_vms.client.entity.ClientDocument;
import com.example.potla_vms.client.entity.ClientStatus;
import com.example.potla_vms.client.entity.ContactType;
import com.example.potla_vms.client.entity.DocumentType;
import com.example.potla_vms.client.entity.ReviewStatus;
import com.example.potla_vms.client.mapper.ClientMapper;
import com.example.potla_vms.client.repository.ClientContactRepository;
import com.example.potla_vms.client.repository.ClientDocumentRepository;
import com.example.potla_vms.client.repository.ClientRepository;
import com.example.potla_vms.client.service.ClientNotifier;
import com.example.potla_vms.client.service.ClientRegistrationService;
import com.example.potla_vms.client.service.RequiredDocumentPolicy;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.config.AppProperties;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.storage.FileStorageService;
import com.example.potla_vms.common.storage.FileValidator;
import com.example.potla_vms.common.util.ClientInfo;
import com.example.potla_vms.common.util.TokenUtil;

@Service
public class ClientRegistrationServiceImpl implements ClientRegistrationService {

    static final int MAX_DOCUMENTS_PER_REGISTRATION = 10;

    private final ClientRepository clientRepository;
    private final ClientContactRepository contactRepository;
    private final ClientDocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService storage;
    private final RequiredDocumentPolicy documentPolicy;
    private final AuditLogService audit;
    private final ClientNotifier notifier;
    private final AppProperties props;

    public ClientRegistrationServiceImpl(ClientRepository clientRepository, ClientContactRepository contactRepository,
                                         ClientDocumentRepository documentRepository, UserRepository userRepository,
                                         RoleRepository roleRepository, PasswordEncoder passwordEncoder,
                                         FileStorageService storage, RequiredDocumentPolicy documentPolicy,
                                         AuditLogService audit, ClientNotifier notifier, AppProperties props) {
        this.clientRepository = clientRepository;
        this.contactRepository = contactRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.storage = storage;
        this.documentPolicy = documentPolicy;
        this.audit = audit;
        this.notifier = notifier;
        this.props = props;
    }

    @Override
    @Transactional
    public RegistrationResponse register(ClientRegistrationRequest request, List<MultipartFile> files,
                                         List<String> documentTypes, ClientInfo clientInfo) {
        ClientProfileRequest company = request.company();
        ClientAdminRequest admin = request.admin();

        // ---- field level business validation
        String email = admin.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("EMAIL_ALREADY_EXISTS", "An account with this email already exists.");
        }
        String pan = ClientMapper.cleanUpper(company.panNumber());
        String gst = ClientMapper.cleanUpper(company.gstNumber());
        String registration = ClientMapper.cleanUpper(company.registrationNumber());
        if (pan == null && gst == null && registration == null) {
            throw new BusinessRuleException("COMPANY_IDENTIFIER_REQUIRED",
                    "Provide at least one of PAN, GSTIN or company registration number.");
        }
        if (gst != null && clientRepository.existsByGstNumber(gst)) {
            throw new DuplicateResourceException("CLIENT_ALREADY_REGISTERED", "A company with this GSTIN is already registered.");
        }
        if (registration != null && clientRepository.existsByRegistrationNumber(registration)) {
            throw new DuplicateResourceException("CLIENT_ALREADY_REGISTERED",
                    "A company with this registration number is already registered.");
        }

        // ---- documents: pairing, type, size, content and "required documents" validation
        List<MultipartFile> uploads = files == null ? List.of() : files;
        List<String> typeNames = documentTypes == null ? List.of() : documentTypes;
        if (uploads.size() != typeNames.size()) {
            throw new BusinessRuleException("DOCUMENT_TYPE_MISMATCH", "Each uploaded file needs a document type.");
        }
        if (uploads.size() > MAX_DOCUMENTS_PER_REGISTRATION) {
            throw new BusinessRuleException("TOO_MANY_DOCUMENTS",
                    "You can upload at most " + MAX_DOCUMENTS_PER_REGISTRATION + " documents at registration.");
        }
        List<DocumentType> types = new ArrayList<>();
        for (String name : typeNames) {
            types.add(parseType(name));
        }
        Set<DocumentType> provided = new HashSet<>(types);
        List<DocumentType> missing = documentPolicy.missingFrom(pan, gst, provided);
        if (!missing.isEmpty()) {
            throw new BusinessRuleException("REQUIRED_DOCUMENTS_MISSING",
                    "Please upload the required documents: " + RequiredDocumentPolicy.names(missing) + ".");
        }
        long maxBytes = props.storage().maxFileSizeMb() * 1024L * 1024L;
        List<FileValidator.ValidatedFile> validated = new ArrayList<>();
        for (MultipartFile file : uploads) {
            validated.add(FileValidator.validate(file, maxBytes));
        }

        // ---- create the client (PENDING), its company administrator and the primary contact
        Instant now = Instant.now();
        Client client = new Client();
        client.setCompanyName(company.companyName().trim());
        client.setRegistrationNumber(registration);
        client.setPanNumber(pan);
        client.setGstNumber(gst);
        client.setIndustry(ClientMapper.clean(company.industry()));
        client.setWebsite(ClientMapper.clean(company.website()));
        client.setDescription(ClientMapper.clean(company.description()));
        client.setAddressLine1(company.addressLine1().trim());
        client.setAddressLine2(ClientMapper.clean(company.addressLine2()));
        client.setCity(company.city().trim());
        client.setState(ClientMapper.clean(company.state()));
        client.setPostalCode(ClientMapper.clean(company.postalCode()));
        client.setCountry(company.country().trim());
        client.setStatus(ClientStatus.PENDING);
        client.setStatusChangedAt(now);
        client.setSubmittedAt(now);
        client = clientRepository.save(client);

        Role clientRole = roleRepository.findByName(RoleNames.CLIENT)
                .orElseThrow(() -> new IllegalStateException("CLIENT role is missing; check Flyway migrations"));
        User user = new User();
        user.setEmail(email);
        user.setFullName(admin.fullName().trim());
        user.setPhone(ClientMapper.clean(admin.phone()));
        user.setRole(clientRole);
        user.setStatus(UserStatus.ACTIVE);
        user.setPasswordHash(passwordEncoder.encode(admin.password()));
        user.setPasswordChangedAt(now);
        user.setMustChangePassword(false);
        user.setClientId(client.getId());
        user.setClientAdmin(true);
        user = userRepository.save(user);

        ClientContact contact = new ClientContact();
        contact.setClient(client);
        contact.setContactType(ContactType.GENERAL);
        contact.setName(admin.fullName().trim());
        contact.setDesignation(ClientMapper.clean(admin.designation()));
        contact.setEmail(email);
        contact.setPhone(admin.phone().trim());
        contact.setPrimaryContact(true);
        contactRepository.save(contact);

        // ---- store the documents; remove already stored files if anything fails
        List<String> storedKeys = new ArrayList<>();
        try {
            for (int i = 0; i < uploads.size(); i++) {
                MultipartFile file = uploads.get(i);
                FileValidator.ValidatedFile info = validated.get(i);
                String key = storage.store(file, "clients/" + client.getId(), info.extension());
                storedKeys.add(key);
                documentRepository.save(newDocument(client, types.get(i), info, key, file, now, user.getId()));
            }
        } catch (RuntimeException e) {
            storedKeys.forEach(storage::delete);
            throw e;
        }

        audit.recordAs(user.getId(), email, "CLIENT", client.getId(), "REGISTERED", null, ClientStatus.PENDING.name(), null);
        notifier.staff("CLIENT_REGISTERED", "New client registration",
                client.getCompanyName() + " has registered and is waiting for review.", "/clients/" + client.getId());
        notifier.email(email, admin.fullName().trim(), "VMS - we received your registration",
                "Thank you for registering " + client.getCompanyName() + ". Our team will verify your details and documents "
                        + "and you will be notified by email once the review is complete. You can already sign in to follow the status.");

        return new RegistrationResponse(client.getId(), client.getCompanyName(), client.getStatus().name());
    }

    @Override
    public RegistrationConfigResponse config() {
        Map<String, String> conditional = new LinkedHashMap<>();
        conditional.put("panNumber", DocumentType.PAN_CARD.name());
        conditional.put("gstNumber", DocumentType.GST_CERTIFICATE.name());
        return new RegistrationConfigResponse(
                documentPolicy.baseRequired().stream().map(Enum::name).toList(),
                conditional,
                java.util.Arrays.stream(DocumentType.values()).map(Enum::name).toList(),
                props.storage().maxFileSizeMb(),
                FileValidator.ALLOWED_EXTENSIONS,
                props.client().allowResubmission());
    }

    static ClientDocument newDocument(Client client, DocumentType type, FileValidator.ValidatedFile info, String key,
                                      MultipartFile file, Instant now, Long uploadedBy) {
        ClientDocument d = new ClientDocument();
        d.setClient(client);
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
        d.setReviewStatus(ReviewStatus.PENDING);
        d.setUploadedAt(now);
        d.setUploadedBy(uploadedBy);
        return d;
    }

    static DocumentType parseType(String name) {
        try {
            return DocumentType.valueOf(name == null ? "" : name.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException("INVALID_DOCUMENT_TYPE", "Unknown document type: " + name);
        }
    }
}
