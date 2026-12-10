package com.example.potla_vms.client.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.auth.service.SessionService;
import com.example.potla_vms.client.dto.ClientProfileRequest;
import com.example.potla_vms.client.dto.ClientResponse;
import com.example.potla_vms.client.dto.ClientSummaryResponse;
import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.entity.ClientContact;
import com.example.potla_vms.client.entity.ClientStatus;
import com.example.potla_vms.client.entity.DocumentType;
import com.example.potla_vms.client.mapper.ClientMapper;
import com.example.potla_vms.client.repository.ClientContactRepository;
import com.example.potla_vms.client.repository.ClientRepository;
import com.example.potla_vms.client.service.ClientAccess;
import com.example.potla_vms.client.service.ClientNotifier;
import com.example.potla_vms.client.service.ClientService;
import com.example.potla_vms.client.service.RequiredDocumentPolicy;
import com.example.potla_vms.common.audit.AuditLogResponse;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.config.AppProperties;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.common.security.SecurityUtils;

import jakarta.persistence.criteria.Predicate;

@Service
public class ClientServiceImpl implements ClientService {

    static final String ENTITY = "CLIENT";
    private static final Set<String> STATUS_ACTIONS =
            Set.of("REGISTERED", "APPROVED", "REJECTED", "SUSPENDED", "REACTIVATED", "RESUBMITTED");

    private final ClientRepository clientRepository;
    private final ClientContactRepository contactRepository;
    private final UserRepository userRepository;
    private final SessionService sessionService;
    private final AuditLogService audit;
    private final ClientNotifier notifier;
    private final RequiredDocumentPolicy documentPolicy;
    private final AppProperties props;

    public ClientServiceImpl(ClientRepository clientRepository, ClientContactRepository contactRepository,
                             UserRepository userRepository, SessionService sessionService, AuditLogService audit,
                             ClientNotifier notifier, RequiredDocumentPolicy documentPolicy, AppProperties props) {
        this.clientRepository = clientRepository;
        this.contactRepository = contactRepository;
        this.userRepository = userRepository;
        this.sessionService = sessionService;
        this.audit = audit;
        this.notifier = notifier;
        this.documentPolicy = documentPolicy;
        this.props = props;
    }

    // ------------------------------------------------------------------ queries

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ClientSummaryResponse> search(String query, String status, Pageable pageable) {
        final ClientStatus statusFilter = parseStatus(status);
        Specification<Client> spec = (root, q, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                String like = "%" + query.trim().toLowerCase() + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("companyName")), like),
                        cb.like(cb.lower(root.get("city")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("panNumber"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("gstNumber"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("registrationNumber"), "")), like)));
            }
            if (statusFilter != null) {
                p.add(cb.equal(root.get("status"), statusFilter));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        Page<Client> page = clientRepository.findAll(spec, pageable);
        List<Long> ids = page.getContent().stream().map(Client::getId).toList();
        Map<Long, ClientContact> primaries = ids.isEmpty() ? Map.of()
                : contactRepository.findByClient_IdInAndPrimaryContactTrue(ids).stream()
                        .collect(Collectors.toMap(c -> c.getClient().getId(), Function.identity(), (a, b) -> a));
        return PageResponse.of(page.map(c -> ClientMapper.toSummary(c, primaries.get(c.getId()))));
    }

    @Override
    @Transactional(readOnly = true)
    public ClientResponse get(ClientAccess access) {
        return toResponse(find(access.clientId()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLogResponse> statusHistory(ClientAccess access) {
        find(access.clientId());
        return audit.history(ENTITY, access.clientId()).stream()
                .filter(h -> STATUS_ACTIONS.contains(h.action()))
                .toList();
    }

    // ------------------------------------------------------------------ profile

    @Override
    @Transactional
    public ClientResponse updateProfile(ClientAccess access, ClientProfileRequest request) {
        Client client = find(access.clientId());
        access.assertCanModify(client);

        String companyName = request.companyName().trim();
        String pan = ClientMapper.cleanUpper(request.panNumber());
        String gst = ClientMapper.cleanUpper(request.gstNumber());
        String registration = ClientMapper.cleanUpper(request.registrationNumber());

        if (!access.staff() && client.getStatus() == ClientStatus.APPROVED
                && kycChanged(client, companyName, pan, gst, registration)) {
            throw new BusinessRuleException("KYC_FIELDS_LOCKED",
                    "Company name and tax identifiers cannot be changed after approval. Contact the VMS team to request a change.");
        }
        if (pan == null && gst == null && registration == null) {
            throw new BusinessRuleException("COMPANY_IDENTIFIER_REQUIRED",
                    "Provide at least one of PAN, GSTIN or company registration number.");
        }
        if (gst != null && clientRepository.existsByGstNumberAndIdNot(gst, client.getId())) {
            throw new DuplicateResourceException("CLIENT_ALREADY_REGISTERED", "Another company already uses this GSTIN.");
        }
        if (registration != null && clientRepository.existsByRegistrationNumberAndIdNot(registration, client.getId())) {
            throw new DuplicateResourceException("CLIENT_ALREADY_REGISTERED",
                    "Another company already uses this registration number.");
        }

        client.setCompanyName(companyName);
        client.setPanNumber(pan);
        client.setGstNumber(gst);
        client.setRegistrationNumber(registration);
        client.setIndustry(ClientMapper.clean(request.industry()));
        client.setWebsite(ClientMapper.clean(request.website()));
        client.setDescription(ClientMapper.clean(request.description()));
        client.setAddressLine1(request.addressLine1().trim());
        client.setAddressLine2(ClientMapper.clean(request.addressLine2()));
        client.setCity(request.city().trim());
        client.setState(ClientMapper.clean(request.state()));
        client.setPostalCode(ClientMapper.clean(request.postalCode()));
        client.setCountry(request.country().trim());
        clientRepository.save(client);

        audit.record(ENTITY, client.getId(), "PROFILE_UPDATED", null, null, access.staff() ? "Updated by VMS staff" : null);
        return toResponse(client);
    }

    private boolean kycChanged(Client c, String name, String pan, String gst, String registration) {
        return !c.getCompanyName().equals(name)
                || !java.util.Objects.equals(c.getPanNumber(), pan)
                || !java.util.Objects.equals(c.getGstNumber(), gst)
                || !java.util.Objects.equals(c.getRegistrationNumber(), registration);
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    @Transactional
    public ClientResponse approve(Long clientId) {
        Client client = find(clientId);
        requireStatus(client, ClientStatus.PENDING, "Only a pending registration can be approved.");
        List<DocumentType> missing = documentPolicy.missingFor(client);
        if (!missing.isEmpty()) {
            throw new BusinessRuleException("REQUIRED_DOCUMENTS_MISSING",
                    "Cannot approve: required documents are missing or rejected: " + RequiredDocumentPolicy.names(missing) + ".");
        }
        transition(client, ClientStatus.APPROVED, null, "APPROVED", true);

        notifier.inApp(clientId, "CLIENT_APPROVED", "Your company has been approved",
                client.getCompanyName() + " is approved. You now have full access.", "/company");
        notifier.emailPrimaryContact(clientId, "VMS - your company has been approved",
                "Good news: " + client.getCompanyName() + " has been verified and approved. You can now sign in and use the portal.");
        return toResponse(client);
    }

    @Override
    @Transactional
    public ClientResponse reject(Long clientId, String reason) {
        Client client = find(clientId);
        requireStatus(client, ClientStatus.PENDING, "Only a pending registration can be rejected.");
        transition(client, ClientStatus.REJECTED, reason.trim(), "REJECTED", true);

        String hint = props.client().allowResubmission()
                ? " Please correct the details, upload the requested documents and resubmit for review."
                : "";
        notifier.inApp(clientId, "CLIENT_REJECTED", "Your registration was rejected", "Reason: " + reason.trim() + hint, "/company");
        notifier.emailPrimaryContact(clientId, "VMS - your registration needs attention",
                "Your registration for " + client.getCompanyName() + " could not be approved.\n\nReason: " + reason.trim() + "\n\n" + hint.trim());
        return toResponse(client);
    }

    @Override
    @Transactional
    public ClientResponse suspend(Long clientId, String reason) {
        Client client = find(clientId);
        requireStatus(client, ClientStatus.APPROVED, "Only an approved client can be suspended.");
        transition(client, ClientStatus.SUSPENDED, reason.trim(), "SUSPENDED", false);

        for (User user : userRepository.findByClientIdOrderByFullNameAsc(clientId)) {
            sessionService.revokeAllForUser(user.getId(), "CLIENT_SUSPENDED", null);
        }
        notifier.emailPrimaryContact(clientId, "VMS - your company account is suspended",
                "The account of " + client.getCompanyName() + " has been suspended.\n\nReason: " + reason.trim()
                        + "\n\nPlease contact the VMS team to resolve this.");
        return toResponse(client);
    }

    @Override
    @Transactional
    public ClientResponse activate(Long clientId) {
        Client client = find(clientId);
        requireStatus(client, ClientStatus.SUSPENDED, "Only a suspended client can be reactivated.");
        transition(client, ClientStatus.APPROVED, null, "REACTIVATED", false);

        notifier.inApp(clientId, "CLIENT_REACTIVATED", "Your company account is active again",
                client.getCompanyName() + " has been reactivated.", "/company");
        notifier.emailPrimaryContact(clientId, "VMS - your company account is active again",
                "The account of " + client.getCompanyName() + " has been reactivated. You can sign in again.");
        return toResponse(client);
    }

    @Override
    @Transactional
    public ClientResponse resubmit(ClientAccess access) {
        if (access.staff()) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "Only the client company can resubmit its registration.");
        }
        Client client = find(access.clientId());
        if (!props.client().allowResubmission()) {
            throw new BusinessRuleException("RESUBMISSION_NOT_ALLOWED", "Resubmission is not allowed. Contact the VMS team.");
        }
        requireStatus(client, ClientStatus.REJECTED, "Only a rejected registration can be resubmitted.");
        List<DocumentType> missing = documentPolicy.missingFor(client);
        if (!missing.isEmpty()) {
            throw new BusinessRuleException("REQUIRED_DOCUMENTS_MISSING",
                    "Upload the required documents before resubmitting: " + RequiredDocumentPolicy.names(missing) + ".");
        }
        Instant now = Instant.now();
        client.setStatus(ClientStatus.PENDING);
        client.setStatusReason(null);
        client.setStatusChangedAt(now);
        client.setSubmittedAt(now);
        client.setReviewedAt(null);
        client.setReviewedBy(null);
        client.setResubmissionCount(client.getResubmissionCount() + 1);
        clientRepository.save(client);
        audit.record(ENTITY, client.getId(), "RESUBMITTED", ClientStatus.REJECTED.name(), ClientStatus.PENDING.name(), null);

        notifier.staff("CLIENT_RESUBMITTED", "Client resubmitted for review",
                client.getCompanyName() + " corrected its registration and is waiting for review.", "/clients/" + client.getId());
        return toResponse(client);
    }

    // ------------------------------------------------------------------ helpers

    private void transition(Client client, ClientStatus target, String reason, String action, boolean review) {
        ClientStatus previous = client.getStatus();
        Instant now = Instant.now();
        client.setStatus(target);
        client.setStatusReason(reason);
        client.setStatusChangedAt(now);
        if (review) {
            client.setReviewedAt(now);
            client.setReviewedBy(SecurityUtils.currentUser().map(u -> u.userId()).orElse(null));
        }
        clientRepository.save(client);
        audit.record(ENTITY, client.getId(), action, previous.name(), target.name(), reason);
    }

    private void requireStatus(Client client, ClientStatus expected, String message) {
        if (client.getStatus() != expected) {
            throw new BusinessRuleException("INVALID_STATUS_TRANSITION",
                    message + " Current status: " + client.getStatus().name() + ".");
        }
    }

    private ClientResponse toResponse(Client client) {
        List<DocumentType> required = documentPolicy.requiredFor(client);
        List<DocumentType> missing = documentPolicy.missingFor(client);
        boolean canResubmit = client.getStatus() == ClientStatus.REJECTED && props.client().allowResubmission()
                && missing.isEmpty();
        return ClientMapper.toResponse(client, required.stream().map(Enum::name).toList(),
                missing.stream().map(Enum::name).toList(), canResubmit);
    }

    private Client find(Long id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CLIENT_NOT_FOUND", "Client not found."));
    }

    private static ClientStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return ClientStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException("INVALID_STATUS_FILTER", "Status must be PENDING, APPROVED, REJECTED or SUSPENDED.");
        }
    }
}
