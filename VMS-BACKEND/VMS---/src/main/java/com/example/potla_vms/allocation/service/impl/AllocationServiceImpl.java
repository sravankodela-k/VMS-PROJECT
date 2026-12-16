package com.example.potla_vms.allocation.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.allocation.config.AllocationSettings;
import com.example.potla_vms.allocation.dto.AllocateRequest;
import com.example.potla_vms.allocation.dto.AllocationDeclineRequest;
import com.example.potla_vms.allocation.dto.AllocationHistoryResponse;
import com.example.potla_vms.allocation.dto.AllocationResponse;
import com.example.potla_vms.allocation.dto.AllocationRevokeRequest;
import com.example.potla_vms.allocation.dto.AllocationStatsResponse;
import com.example.potla_vms.allocation.dto.AllocationTermsRequest;
import com.example.potla_vms.allocation.dto.ReallocateRequest;
import com.example.potla_vms.allocation.dto.SubmissionEligibilityResponse;
import com.example.potla_vms.allocation.dto.VendorAllocationResponse;
import com.example.potla_vms.allocation.dto.VendorSuggestionResponse;
import com.example.potla_vms.allocation.entity.Allocation;
import com.example.potla_vms.allocation.entity.AllocationHistory;
import com.example.potla_vms.allocation.entity.AllocationRule;
import com.example.potla_vms.allocation.entity.AllocationStatus;
import com.example.potla_vms.allocation.entity.ReallocationPolicy;
import com.example.potla_vms.allocation.mapper.AllocationMapper;
import com.example.potla_vms.allocation.repository.AllocationHistoryRepository;
import com.example.potla_vms.allocation.repository.AllocationRepository;
import com.example.potla_vms.allocation.service.AllocationAccess;
import com.example.potla_vms.allocation.service.AllocationActor;
import com.example.potla_vms.allocation.service.AllocationNotifier;
import com.example.potla_vms.allocation.service.AllocationRuleService;
import com.example.potla_vms.allocation.service.AllocationService;
import com.example.potla_vms.allocation.service.SubmissionRules;
import com.example.potla_vms.allocation.service.VendorMatchingService;
import com.example.potla_vms.client.entity.ClientStatus;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.ApiException;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.common.security.SecurityUtils;
import com.example.potla_vms.requirement.entity.Requirement;
import com.example.potla_vms.requirement.entity.RequirementStatus;
import com.example.potla_vms.requirement.repository.RequirementRepository;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorStatus;
import com.example.potla_vms.vendor.repository.VendorRepository;

import jakarta.persistence.criteria.Predicate;

@Service
public class AllocationServiceImpl implements AllocationService {

    private static final Logger log = LoggerFactory.getLogger(AllocationServiceImpl.class);

    static final String ENTITY = "ALLOCATION";
    private static final Set<AllocationStatus> LIVE = EnumSet.of(AllocationStatus.PENDING, AllocationStatus.ACCEPTED);
    private static final Set<RequirementStatus> NOT_YET_APPROVED =
            EnumSet.of(RequirementStatus.DRAFT, RequirementStatus.PENDING_APPROVAL, RequirementStatus.REJECTED);

    private final AllocationRepository allocationRepository;
    private final AllocationHistoryRepository historyRepository;
    private final RequirementRepository requirementRepository;
    private final VendorRepository vendorRepository;
    private final AllocationRuleService rules;
    private final VendorMatchingService matching;
    private final AllocationNotifier notifier;
    private final AuditLogService audit;
    private final AllocationAccess access;
    private final AllocationSettings settings;

    public AllocationServiceImpl(AllocationRepository allocationRepository,
                                 AllocationHistoryRepository historyRepository,
                                 RequirementRepository requirementRepository, VendorRepository vendorRepository,
                                 AllocationRuleService rules, VendorMatchingService matching,
                                 AllocationNotifier notifier, AuditLogService audit, AllocationAccess access,
                                 AllocationSettings settings) {
        this.allocationRepository = allocationRepository;
        this.historyRepository = historyRepository;
        this.requirementRepository = requirementRepository;
        this.vendorRepository = vendorRepository;
        this.rules = rules;
        this.matching = matching;
        this.notifier = notifier;
        this.audit = audit;
        this.access = access;
        this.settings = settings;
    }

    // ================================================================== queries

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AllocationResponse> search(String query, Long requirementId, Long vendorId, String status,
                                                   Pageable pageable) {
        AllocationActor actor = access.currentActor();
        AllocationStatus statusFilter = parseStatus(status);
        Long vendorScope = vendorId;
        if (actor.vendor()) {
            access.requireAuthority("ALLOCATION_VIEW_OWN");
            vendorScope = access.requireVendorId(actor);
        } else if (!actor.clientUser()) {
            access.requireAuthority("ALLOCATION_VIEW");
        }
        Page<Allocation> page = allocationRepository.findAll(
                buildSpec(actor, query, requirementId, vendorScope, statusFilter, false), pageable);
        return PageResponse.of(new PageImpl<>(toResponses(page.getContent(), actor), pageable, page.getTotalElements()));
    }

    @Override
    @Transactional(readOnly = true)
    public AllocationResponse get(Long id) {
        AllocationActor actor = access.currentActor();
        return toResponse(findAccessible(id, actor), actor);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AllocationResponse> listForRequirement(Long requirementId) {
        AllocationActor actor = access.currentActor();
        Requirement req = findRequirement(requirementId);
        if (actor.vendor()) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "Vendors can only see their own allocations.");
        }
        if (actor.clientUser()) {
            if (!req.getClient().getId().equals(actor.clientId())) {
                throw new ForbiddenOperationException("ACCESS_DENIED", "You can only access your own company's requirements.");
            }
        } else {
            access.requireAuthority("ALLOCATION_VIEW");
        }
        return toResponses(allocationRepository.findByRequirement_IdOrderByAllocatedAtDescIdDesc(requirementId), actor);
    }

    @Override
    @Transactional(readOnly = true)
    public List<VendorAllocationResponse> listForVendor(String vendorRef, String status) {
        AllocationActor actor = access.currentActor();
        if (actor.clientUser()) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "Clients cannot view vendor allocations.");
        }
        Long vendorId;
        if (actor.vendor()) {
            access.requireAuthority("ALLOCATION_VIEW_OWN");
            Long own = access.requireVendorId(actor);
            String ref = vendorRef == null ? "" : vendorRef.trim();
            if (!"me".equalsIgnoreCase(ref) && !String.valueOf(own).equals(ref)) {
                throw new ForbiddenOperationException("ACCESS_DENIED", "You can only access your own agency's allocations.");
            }
            vendorId = own;
        } else {
            access.requireAuthority("ALLOCATION_VIEW");
            vendorId = parseVendorId(vendorRef);
            if (!vendorRepository.existsById(vendorId)) {
                throw new ResourceNotFoundException("VENDOR_NOT_FOUND", "Vendor not found.");
            }
        }
        AllocationStatus statusFilter = parseStatus(status);
        List<Allocation> list = statusFilter == null
                ? allocationRepository.findByVendor_IdOrderByAllocatedAtDescIdDesc(vendorId)
                : allocationRepository.findByVendor_IdAndStatusOrderByAllocatedAtDescIdDesc(vendorId, statusFilter);
        LocalDate today = LocalDate.now();
        return list.stream()
                .map(a -> AllocationMapper.toVendorContract(a, SubmissionRules.evaluate(a, today))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AllocationHistoryResponse> history(Long id) {
        AllocationActor actor = access.currentActor();
        if (actor.clientUser()) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "Clients cannot view allocation history.");
        }
        Allocation a = findAccessible(id, actor);
        return historyRepository.findByAllocation_IdOrderByCreatedAtDescIdDesc(a.getId()).stream()
                .map(AllocationMapper::toHistory).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AllocationStatsResponse stats() {
        AllocationActor actor = access.currentActor();
        Long vendorScope = null;
        List<Object[]> rows;
        if (actor.vendor()) {
            access.requireAuthority("ALLOCATION_VIEW_OWN");
            vendorScope = access.requireVendorId(actor);
            rows = allocationRepository.countByStatusForVendor(vendorScope);
        } else if (actor.clientUser()) {
            rows = allocationRepository.countByStatusForClient(actor.clientId());
        } else {
            access.requireAuthority("ALLOCATION_VIEW");
            rows = allocationRepository.countByStatusAll();
        }
        Map<AllocationStatus, Long> counts = new EnumMap<>(AllocationStatus.class);
        for (Object[] row : rows) {
            counts.put((AllocationStatus) row[0], ((Number) row[1]).longValue());
        }
        long total = counts.values().stream().mapToLong(Long::longValue).sum();
        long overdue = allocationRepository.count(buildSpec(actor, null, null, vendorScope, null, true));
        return new AllocationStatsResponse(total, counts.getOrDefault(AllocationStatus.PENDING, 0L),
                counts.getOrDefault(AllocationStatus.ACCEPTED, 0L), counts.getOrDefault(AllocationStatus.DECLINED, 0L),
                counts.getOrDefault(AllocationStatus.EXPIRED, 0L), counts.getOrDefault(AllocationStatus.REVOKED, 0L),
                overdue);
    }

    @Override
    @Transactional(readOnly = true)
    public SubmissionEligibilityResponse eligibility(Long id) {
        AllocationActor actor = access.currentActor();
        if (actor.clientUser()) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "Clients cannot check submission eligibility.");
        }
        return SubmissionRules.evaluate(findAccessible(id, actor), LocalDate.now());
    }

    // ================================================================== staff actions

    @Override
    @Transactional
    public List<AllocationResponse> allocate(Long requirementId, AllocateRequest request) {
        AllocationActor actor = requireStaff("ALLOCATION_CREATE");
        Requirement req = findRequirement(requirementId);
        assertAllocatable(req);

        AllocationRule rule = rules.currentRule();
        Set<Long> vendorIds = new LinkedHashSet<>();
        for (Long id : request.vendorIds()) {
            if (id != null) {
                vendorIds.add(id);
            }
        }
        if (vendorIds.isEmpty()) {
            throw new BusinessRuleException("NO_VENDORS_SELECTED", "Select at least one vendor.");
        }

        List<Vendor> vendors = new ArrayList<>();
        for (Long vendorId : vendorIds) {
            Vendor vendor = vendorRepository.findById(vendorId)
                    .orElseThrow(() -> new ResourceNotFoundException("VENDOR_NOT_FOUND", "Vendor " + vendorId + " was not found."));
            assertVendorActive(vendor);
            if (allocationRepository.existsByRequirement_IdAndVendor_IdAndStatusIn(req.getId(), vendorId, LIVE)) {
                throw new DuplicateResourceException("ALLOCATION_ALREADY_ACTIVE",
                        vendor.getAgencyName() + " already holds a live allocation of this requirement.");
            }
            vendors.add(vendor);
        }
        assertVendorLimit(req, rule, vendors.size());

        Instant now = Instant.now();
        Terms terms = resolveTerms(rule, request.submissionDeadline(), request.responseHours(), request.slaHours(),
                request.submissionCap(), now, LocalDate.now());

        List<Allocation> created = new ArrayList<>();
        for (Vendor vendor : vendors) {
            VendorSuggestionResponse score = matching.scoreVendor(req, vendor);
            created.add(createAllocation(req, vendor, terms, request.notes(), score, null, 0, "ALLOCATED",
                    "Allocated to " + vendor.getAgencyName(), actor.user().getId(), now));
        }
        created.forEach(notifier::offered);
        return toResponses(created, actor);
    }

    @Override
    @Transactional
    public AllocationResponse revoke(Long id, AllocationRevokeRequest request) {
        AllocationActor actor = requireStaff("ALLOCATION_MANAGE");
        Allocation a = find(id);
        if (!a.getStatus().isLive()) {
            throw new BusinessRuleException("ALLOCATION_NOT_LIVE",
                    "Only pending or accepted allocations can be revoked. Current status: " + a.getStatus().name() + ".");
        }
        AllocationStatus old = a.getStatus();
        String reason = request.reason().trim();
        Instant now = Instant.now();
        a.setStatus(AllocationStatus.REVOKED);
        a.setStatusReason(cut(reason, 500));
        a.setStatusChangedAt(now);
        Allocation saved = allocationRepository.save(a);
        history(saved, "REVOKED", old, AllocationStatus.REVOKED, reason);
        audit.record(ENTITY, saved.getId(), "REVOKED", old.name(), AllocationStatus.REVOKED.name(), reason);
        notifier.revoked(saved, reason);
        return toResponse(saved, actor);
    }

    @Override
    @Transactional
    public AllocationResponse updateTerms(Long id, AllocationTermsRequest request) {
        AllocationActor actor = requireStaff("ALLOCATION_MANAGE");
        Allocation a = find(id);
        if (!a.getStatus().isLive()) {
            throw new BusinessRuleException("ALLOCATION_NOT_LIVE",
                    "Only pending or accepted allocations can be changed. Current status: " + a.getStatus().name() + ".");
        }
        Instant now = Instant.now();
        LocalDate today = LocalDate.now();
        if (request.submissionDeadline().isBefore(today)) {
            throw new BusinessRuleException("SUBMISSION_DEADLINE_PASSED", "The submission deadline cannot be in the past.");
        }
        if (request.submissionCap() < a.getSubmissionsCount()) {
            throw new BusinessRuleException("CAP_BELOW_SUBMISSIONS", "The cap cannot be lower than the "
                    + a.getSubmissionsCount() + " candidates already submitted.");
        }
        if (request.extendResponseHours() != null && a.getStatus() != AllocationStatus.PENDING) {
            throw new BusinessRuleException("RESPONSE_WINDOW_NOT_EDITABLE",
                    "The response window can only be extended while the allocation is pending.");
        }

        List<String> changes = new ArrayList<>();
        if (!request.submissionDeadline().equals(a.getSubmissionDeadline())) {
            changes.add("deadline " + a.getSubmissionDeadline() + " -> " + request.submissionDeadline());
            a.setSubmissionDeadline(request.submissionDeadline());
        }
        if (request.submissionCap() != a.getSubmissionCap()) {
            changes.add("cap " + a.getSubmissionCap() + " -> " + request.submissionCap());
            a.setSubmissionCap(request.submissionCap());
        }
        if (request.slaHours() != null && request.slaHours() != a.getSlaHours()) {
            changes.add("SLA " + a.getSlaHours() + "h -> " + request.slaHours() + "h");
            a.setSlaHours(request.slaHours());
            if (a.getStatus() == AllocationStatus.ACCEPTED && a.getRespondedAt() != null) {
                a.setSlaDueAt(a.getRespondedAt().plus(Duration.ofHours(request.slaHours())));
            }
        }
        if (request.extendResponseHours() != null) {
            a.setResponseDeadline(now.plus(Duration.ofHours(request.extendResponseHours())));
            changes.add("response window extended by " + request.extendResponseHours() + "h from now");
        }
        if (a.getStatus() == AllocationStatus.PENDING && a.getSubmissionDeadline()
                .isBefore(a.getResponseDeadline().atZone(ZoneId.systemDefault()).toLocalDate())) {
            throw new BusinessRuleException("SUBMISSION_DEADLINE_TOO_EARLY",
                    "The submission deadline must not be earlier than the vendor's response deadline.");
        }
        if (changes.isEmpty()) {
            throw new BusinessRuleException("NO_CHANGES", "Nothing to change: the terms are identical.");
        }

        String summary = String.join("; ", changes);
        Allocation saved = allocationRepository.save(a);
        history(saved, "TERMS_CHANGED", saved.getStatus(), saved.getStatus(), request.reason().trim() + " (" + summary + ")");
        audit.record(ENTITY, saved.getId(), "TERMS_CHANGED", null, summary, request.reason().trim());
        notifier.termsChanged(saved, summary);
        return toResponse(saved, actor);
    }

    @Override
    @Transactional
    public AllocationResponse reallocate(Long id, ReallocateRequest request) {
        AllocationActor actor = requireStaff("ALLOCATION_MANAGE");
        Allocation source = find(id);
        if (!source.getStatus().isReassignable()) {
            throw new BusinessRuleException("ALLOCATION_NOT_REASSIGNABLE",
                    "Only declined, expired or revoked allocations can be reassigned. Current status: "
                            + source.getStatus().name() + ".");
        }
        if (allocationRepository.existsByReallocatedFromId(source.getId())) {
            throw new DuplicateResourceException("ALLOCATION_ALREADY_REALLOCATED",
                    "This allocation has already been reassigned.");
        }
        Requirement req = source.getRequirement();
        assertAllocatable(req);

        Vendor vendor = vendorRepository.findById(request.vendorId())
                .orElseThrow(() -> new ResourceNotFoundException("VENDOR_NOT_FOUND", "Vendor not found."));
        assertVendorActive(vendor);
        if (source.getStatus() == AllocationStatus.DECLINED && vendor.getId().equals(source.getVendor().getId())) {
            throw new BusinessRuleException("REALLOCATION_SAME_VENDOR",
                    "This vendor declined the allocation. Choose a different vendor.");
        }
        if (allocationRepository.existsByRequirement_IdAndVendor_IdAndStatusIn(req.getId(), vendor.getId(), LIVE)) {
            throw new DuplicateResourceException("ALLOCATION_ALREADY_ACTIVE",
                    vendor.getAgencyName() + " already holds a live allocation of this requirement.");
        }
        AllocationRule rule = rules.currentRule();
        assertVendorLimit(req, rule, 1);

        Instant now = Instant.now();
        LocalDate deadline = request.submissionDeadline() != null ? request.submissionDeadline() : source.getSubmissionDeadline();
        Terms terms = resolveTerms(rule, deadline, request.responseHours(),
                request.slaHours() != null ? request.slaHours() : source.getSlaHours(),
                request.submissionCap() != null ? request.submissionCap() : source.getSubmissionCap(), now, LocalDate.now());

        String reason = request.reason().trim();
        VendorSuggestionResponse score = matching.scoreVendor(req, vendor);
        Allocation created = createAllocation(req, vendor, terms, request.notes(), score, source.getId(),
                source.getReallocationDepth() + 1, "REALLOCATED",
                "Reallocated from allocation #" + source.getId() + ": " + reason, actor.user().getId(), now);
        history(source, "REALLOCATED_TO", source.getStatus(), source.getStatus(),
                "Reassigned to " + vendor.getAgencyName() + " (allocation #" + created.getId() + "): " + reason);
        notifier.offered(created);
        return toResponse(created, actor);
    }

    // ================================================================== vendor actions

    @Override
    @Transactional
    public AllocationResponse accept(Long id) {
        AllocationActor actor = requireVendorResponder();
        Allocation a = findOwn(id, actor);
        assertRespondable(a);
        Instant now = Instant.now();
        if (a.getRequirement().getStatus() != RequirementStatus.OPEN) {
            throw new BusinessRuleException("REQUIREMENT_NOT_OPEN",
                    "The requirement is " + a.getRequirement().getStatus().name() + " and can no longer be accepted.");
        }
        if (LocalDate.now().isAfter(a.getSubmissionDeadline())) {
            throw new BusinessRuleException("ALLOCATION_DEADLINE_PASSED",
                    "The submission deadline (" + a.getSubmissionDeadline() + ") has already passed.");
        }
        a.setStatus(AllocationStatus.ACCEPTED);
        a.setRespondedAt(now);
        a.setRespondedBy(actor.user().getId());
        a.setSlaDueAt(now.plus(Duration.ofHours(a.getSlaHours())));
        a.setStatusChangedAt(now);
        Allocation saved = allocationRepository.save(a);
        history(saved, "ACCEPTED", AllocationStatus.PENDING, AllocationStatus.ACCEPTED, null);
        audit.record(ENTITY, saved.getId(), "ACCEPTED", AllocationStatus.PENDING.name(), AllocationStatus.ACCEPTED.name(), null);
        notifier.accepted(saved);
        return toResponse(saved, actor);
    }

    @Override
    @Transactional
    public AllocationResponse decline(Long id, AllocationDeclineRequest request) {
        AllocationActor actor = requireVendorResponder();
        Allocation a = findOwn(id, actor);
        assertRespondable(a);
        String reason = request.reason().trim();
        Instant now = Instant.now();
        a.setStatus(AllocationStatus.DECLINED);
        a.setDeclineReason(cut(reason, 500));
        a.setRespondedAt(now);
        a.setRespondedBy(actor.user().getId());
        a.setStatusChangedAt(now);
        Allocation saved = allocationRepository.save(a);
        history(saved, "DECLINED", AllocationStatus.PENDING, AllocationStatus.DECLINED, reason);
        audit.record(ENTITY, saved.getId(), "DECLINED", AllocationStatus.PENDING.name(), AllocationStatus.DECLINED.name(), reason);
        notifier.declined(saved);
        maybeAutoReallocate(saved);
        return toResponse(saved, actor);
    }

    // ================================================================== system operations

    @Override
    @Transactional(readOnly = true)
    public List<Long> findExpirableIds(int limit) {
        return allocationRepository.findIdsAwaitingResponseBefore(AllocationStatus.PENDING, Instant.now(),
                PageRequest.of(0, Math.max(limit, 1)));
    }

    @Override
    @Transactional
    public void expire(Long id) {
        Allocation a = allocationRepository.findById(id).orElse(null);
        Instant now = Instant.now();
        if (a == null || a.getStatus() != AllocationStatus.PENDING || !now.isAfter(a.getResponseDeadline())) {
            return;
        }
        a.setStatus(AllocationStatus.EXPIRED);
        a.setStatusReason("No response before " + a.getResponseDeadline());
        a.setStatusChangedAt(now);
        Allocation saved = allocationRepository.save(a);
        history(saved, "EXPIRED", AllocationStatus.PENDING, AllocationStatus.EXPIRED,
                "The response window elapsed without an answer.");
        audit.record(ENTITY, saved.getId(), "EXPIRED", AllocationStatus.PENDING.name(), AllocationStatus.EXPIRED.name(),
                "Response window elapsed");
        notifier.expired(saved);
        maybeAutoReallocate(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> findSlaBreachIds(int limit) {
        return allocationRepository.findIdsWithSlaBreach(AllocationStatus.ACCEPTED, Instant.now(),
                PageRequest.of(0, Math.max(limit, 1)));
    }

    @Override
    @Transactional
    public void flagSlaBreach(Long id) {
        Allocation a = allocationRepository.findById(id).orElse(null);
        Instant now = Instant.now();
        if (a == null || a.getStatus() != AllocationStatus.ACCEPTED || a.getSlaBreachedAt() != null
                || a.getSlaDueAt() == null || !now.isAfter(a.getSlaDueAt()) || a.getSubmissionsCount() > 0) {
            return;
        }
        a.setSlaBreachedAt(now);
        Allocation saved = allocationRepository.save(a);
        history(saved, "SLA_BREACHED", AllocationStatus.ACCEPTED, AllocationStatus.ACCEPTED,
                "No candidate was submitted within the " + saved.getSlaHours() + "h SLA.");
        audit.record(ENTITY, saved.getId(), "SLA_BREACHED", null, "slaDueAt=" + saved.getSlaDueAt(), null);
        notifier.slaBreached(saved);
    }

    // ================================================================== reallocation policy

    /**
     * When the policy is AUTO, a declined or expired allocation is offered to the next best eligible vendor that has
     * not yet been asked about this requirement. Failures never undo the decline / expiry; staff are told instead.
     */
    private void maybeAutoReallocate(Allocation source) {
        AllocationRule rule = rules.currentRule();
        if (rule.getReallocationPolicy() != ReallocationPolicy.AUTO) {
            return;
        }
        try {
            if (source.getReallocationDepth() >= rule.getMaxAutoReallocations()) {
                notifier.autoReallocationSkipped(source, "the limit of " + rule.getMaxAutoReallocations()
                        + " automatic reallocations was reached.");
                return;
            }
            Requirement req = source.getRequirement();
            assertAllocatable(req);
            assertVendorLimit(req, rule, 1);

            Set<Long> alreadyAsked = new HashSet<>();
            for (Allocation existing : allocationRepository.findByRequirement_Id(req.getId())) {
                alreadyAsked.add(existing.getVendor().getId());
            }
            VendorSuggestionResponse next = matching.rank(req, false).stream()
                    .filter(s -> !alreadyAsked.contains(s.vendorId())).findFirst().orElse(null);
            if (next == null) {
                notifier.autoReallocationSkipped(source, "no further eligible vendor is available.");
                return;
            }
            Vendor vendor = vendorRepository.findById(next.vendorId()).orElse(null);
            if (vendor == null) {
                notifier.autoReallocationSkipped(source, "the next vendor could not be loaded.");
                return;
            }
            Instant now = Instant.now();
            Terms terms = resolveTerms(rule, source.getSubmissionDeadline(), null, source.getSlaHours(),
                    source.getSubmissionCap(), now, LocalDate.now());
            Allocation created = createAllocation(req, vendor, terms, source.getNotes(), next, source.getId(),
                    source.getReallocationDepth() + 1, "AUTO_REALLOCATED",
                    "Automatically reallocated from allocation #" + source.getId() + " (" + source.getStatus().name() + ")",
                    null, now);
            history(source, "REALLOCATED_TO", source.getStatus(), source.getStatus(),
                    "Automatically reassigned to " + vendor.getAgencyName() + " (allocation #" + created.getId() + ")");
            notifier.offered(created);
        } catch (ApiException e) {
            log.info("Automatic reallocation of allocation {} skipped: {}", source.getId(), e.getMessage());
            notifier.autoReallocationSkipped(source, e.getMessage());
        }
    }

    // ================================================================== rules and helpers

    private record Terms(LocalDate submissionDeadline, Instant responseDeadline, int slaHours, int cap) {
    }

    private Terms resolveTerms(AllocationRule rule, LocalDate deadline, Integer responseHours, Integer slaHours,
                               Integer cap, Instant now, LocalDate today) {
        if (deadline == null) {
            throw new BusinessRuleException("SUBMISSION_DEADLINE_REQUIRED", "A submission deadline is required.");
        }
        if (deadline.isBefore(today)) {
            throw new BusinessRuleException("SUBMISSION_DEADLINE_PASSED",
                    "The submission deadline cannot be in the past. Enter a new deadline.");
        }
        int response = responseHours != null ? responseHours : rule.getDefaultResponseHours();
        int sla = slaHours != null ? slaHours : rule.getDefaultSlaHours();
        int submissionCap = cap != null ? cap : rule.getDefaultSubmissionCap();
        Instant responseDeadline = now.plus(Duration.ofHours(response));
        LocalDate responseDate = responseDeadline.atZone(ZoneId.systemDefault()).toLocalDate();
        if (deadline.isBefore(responseDate)) {
            throw new BusinessRuleException("SUBMISSION_DEADLINE_TOO_EARLY",
                    "The submission deadline must not be earlier than the vendor's response deadline (" + responseDate + ").");
        }
        return new Terms(deadline, responseDeadline, sla, submissionCap);
    }

    private Allocation createAllocation(Requirement req, Vendor vendor, Terms terms, String notes,
                                        VendorSuggestionResponse score, Long reallocatedFromId, int depth,
                                        String action, String comment, Long allocatedBy, Instant now) {
        Allocation a = new Allocation();
        a.setRequirement(req);
        a.setVendor(vendor);
        a.setStatus(AllocationStatus.PENDING);
        a.setSubmissionDeadline(terms.submissionDeadline());
        a.setResponseDeadline(terms.responseDeadline());
        a.setSlaHours(terms.slaHours());
        a.setSubmissionCap(terms.cap());
        a.setSubmissionsCount(0);
        a.setMatchScore(score == null ? null : score.matchScore());
        a.setNotes(blankToNull(notes));
        a.setAllocatedBy(allocatedBy);
        a.setAllocatedAt(now);
        a.setStatusChangedAt(now);
        a.setReallocatedFromId(reallocatedFromId);
        a.setReallocationDepth(depth);
        Allocation saved = allocationRepository.save(a);
        history(saved, action, null, AllocationStatus.PENDING, comment);
        audit.record(ENTITY, saved.getId(), action, null,
                "requirement=" + req.getRequirementCode() + ", vendor=" + vendor.getAgencyName() + ", deadline="
                        + terms.submissionDeadline() + ", cap=" + terms.cap() + ", sla=" + terms.slaHours() + "h",
                comment);
        return saved;
    }

    private void assertAllocatable(Requirement req) {
        if (NOT_YET_APPROVED.contains(req.getStatus())) {
            throw new BusinessRuleException("REQUIREMENT_NOT_APPROVED",
                    "A requirement must complete approval before it can be allocated. Current status: "
                            + req.getStatus().name() + ".");
        }
        if (req.getStatus() != RequirementStatus.OPEN) {
            throw new BusinessRuleException("REQUIREMENT_NOT_OPEN",
                    "Only open requirements can be allocated. Current status: " + req.getStatus().name() + ".");
        }
        if (req.getClient().getStatus() != ClientStatus.APPROVED) {
            throw new BusinessRuleException("CLIENT_NOT_APPROVED",
                    "The client is " + req.getClient().getStatus().name() + "; requirements cannot be allocated.");
        }
        if (req.getFilledOpenings() >= req.getOpenings()) {
            throw new BusinessRuleException("REQUIREMENT_FILLED", "All openings of this requirement are already filled.");
        }
    }

    /** Rule 4: only approved and active vendors may receive new allocations. */
    private static void assertVendorActive(Vendor vendor) {
        if (vendor.getStatus() != VendorStatus.APPROVED) {
            throw new BusinessRuleException("VENDOR_NOT_ACTIVE",
                    "Only approved and active vendors may receive new allocations. " + vendor.getAgencyName()
                            + " is " + vendor.getStatus().name() + ".");
        }
    }

    private void assertVendorLimit(Requirement req, AllocationRule rule, int adding) {
        long live = allocationRepository.countByRequirement_IdAndStatusIn(req.getId(), LIVE);
        if (live + adding > rule.getMaxVendorsPerRequirement()) {
            throw new BusinessRuleException("MAX_VENDORS_EXCEEDED", "A requirement can be allocated to at most "
                    + rule.getMaxVendorsPerRequirement() + " vendors at a time (" + live + " already live).");
        }
    }

    private void assertRespondable(Allocation a) {
        if (a.getVendor().getStatus() != VendorStatus.APPROVED) {
            throw new BusinessRuleException("VENDOR_NOT_ACTIVE", "Your agency is not active. Please contact the VMS team.");
        }
        if (a.getStatus() != AllocationStatus.PENDING) {
            throw new BusinessRuleException("ALLOCATION_NOT_PENDING",
                    "This allocation is no longer awaiting a response. Current status: " + a.getStatus().name() + ".");
        }
        if (Instant.now().isAfter(a.getResponseDeadline())) {
            throw new BusinessRuleException("ALLOCATION_RESPONSE_EXPIRED",
                    "The response window for this allocation has elapsed.");
        }
    }

    private AllocationActor requireStaff(String authority) {
        AllocationActor actor = access.currentActor();
        if (!actor.staff()) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "Only VMS staff can perform this action.");
        }
        access.requireAuthority(authority);
        return actor;
    }

    private AllocationActor requireVendorResponder() {
        AllocationActor actor = access.currentActor();
        if (!actor.vendor()) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "Only vendor users can accept or decline allocations.");
        }
        access.requireAuthority("ALLOCATION_RESPOND");
        access.requireVendorId(actor);
        return actor;
    }

    /** Rule 6: a vendor can only act on its own agency's allocations. */
    private Allocation findOwn(Long id, AllocationActor actor) {
        Allocation a = find(id);
        if (!a.getVendor().getId().equals(actor.vendorId())) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "You can only access your own agency's allocations.");
        }
        return a;
    }

    private Allocation findAccessible(Long id, AllocationActor actor) {
        Allocation a = find(id);
        if (actor.clientUser()) {
            if (!a.getRequirement().getClient().getId().equals(actor.clientId())) {
                throw new ForbiddenOperationException("ACCESS_DENIED", "You can only access your own company's requirements.");
            }
            return a;
        }
        if (actor.vendor()) {
            access.requireAuthority("ALLOCATION_VIEW_OWN");
            if (!a.getVendor().getId().equals(access.requireVendorId(actor))) {
                throw new ForbiddenOperationException("ACCESS_DENIED", "You can only access your own agency's allocations.");
            }
            return a;
        }
        access.requireAuthority("ALLOCATION_VIEW");
        return a;
    }

    private Allocation find(Long id) {
        return allocationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ALLOCATION_NOT_FOUND", "Allocation not found."));
    }

    private Requirement findRequirement(Long id) {
        return requirementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("REQUIREMENT_NOT_FOUND", "Requirement not found."));
    }

    private AllocationResponse toResponse(Allocation a, AllocationActor actor) {
        return toResponses(List.of(a), actor).get(0);
    }

    private List<AllocationResponse> toResponses(List<Allocation> list, AllocationActor actor) {
        if (list.isEmpty()) {
            return List.of();
        }
        List<Long> ids = list.stream().map(Allocation::getId).toList();
        Map<Long, Long> reallocatedTo = new HashMap<>();
        for (Allocation child : allocationRepository.findByReallocatedFromIdIn(ids)) {
            reallocatedTo.merge(child.getReallocatedFromId(), child.getId(), Math::max);
        }
        Instant now = Instant.now();
        LocalDate today = LocalDate.now();
        return list.stream().map(a -> AllocationMapper.toResponse(a, reallocatedTo.get(a.getId()),
                actor.clientUser(), now, today, settings.dueSoonDays())).toList();
    }

    private Specification<Allocation> buildSpec(AllocationActor actor, String query, Long requirementId, Long vendorId,
                                                AllocationStatus status, boolean overdueOnly) {
        LocalDate today = LocalDate.now();
        return (root, q, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (actor.clientUser()) {
                p.add(cb.equal(root.get("requirement").get("client").get("id"), actor.clientId()));
            }
            if (vendorId != null) {
                p.add(cb.equal(root.get("vendor").get("id"), vendorId));
            }
            if (requirementId != null) {
                p.add(cb.equal(root.get("requirement").get("id"), requirementId));
            }
            if (status != null) {
                p.add(cb.equal(root.get("status"), status));
            }
            if (overdueOnly) {
                p.add(cb.equal(root.get("status"), AllocationStatus.ACCEPTED));
                p.add(cb.lessThan(root.<LocalDate>get("submissionDeadline"), today));
            }
            if (query != null && !query.isBlank()) {
                String like = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("requirement").get("requirementCode")), like),
                        cb.like(cb.lower(root.get("requirement").get("title")), like),
                        cb.like(cb.lower(root.get("vendor").get("agencyName")), like),
                        cb.like(cb.lower(root.get("requirement").get("client").get("companyName")), like)));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    private void history(Allocation a, String action, AllocationStatus oldStatus, AllocationStatus newStatus,
                         String comments) {
        AllocationHistory h = new AllocationHistory();
        h.setAllocation(a);
        h.setAction(action);
        h.setOldStatus(oldStatus == null ? null : oldStatus.name());
        h.setNewStatus(newStatus == null ? null : newStatus.name());
        h.setComments(cut(comments, 1000));
        var user = SecurityUtils.currentUser();
        h.setPerformedBy(user.map(u -> u.userId()).orElse(null));
        h.setPerformedByName(user.map(u -> u.fullName()).orElse("System"));
        h.setPerformedByEmail(user.map(u -> u.email()).orElse(null));
        h.setCreatedAt(Instant.now());
        historyRepository.save(h);
    }

    private static AllocationStatus parseStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return AllocationStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException("INVALID_STATUS_FILTER", "Invalid allocation status: " + raw);
        }
    }

    private static Long parseVendorId(String ref) {
        try {
            return Long.valueOf(ref == null ? "" : ref.trim());
        } catch (NumberFormatException e) {
            throw new BusinessRuleException("INVALID_VENDOR_ID", "Vendor id must be a number.");
        }
    }

    private static String cut(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
