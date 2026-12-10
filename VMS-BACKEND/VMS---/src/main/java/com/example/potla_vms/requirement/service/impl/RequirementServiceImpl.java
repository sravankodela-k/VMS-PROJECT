package com.example.potla_vms.requirement.service.impl;

import java.time.Instant;
import java.time.Year;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.entity.ClientStatus;
import com.example.potla_vms.client.repository.ClientRepository;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.document.DocumentResponse;
import com.example.potla_vms.common.document.DocumentService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.common.security.SecurityUtils;
import com.example.potla_vms.requirement.dto.ApprovalDecisionRequest;
import com.example.potla_vms.requirement.dto.RequirementApprovalResponse;
import com.example.potla_vms.requirement.dto.RequirementDashboardStatsResponse;
import com.example.potla_vms.requirement.dto.RequirementHistoryResponse;
import com.example.potla_vms.requirement.dto.RequirementRequest;
import com.example.potla_vms.requirement.dto.RequirementResponse;
import com.example.potla_vms.requirement.dto.RequirementSkillRequest;
import com.example.potla_vms.requirement.dto.RequirementStatusChangeRequest;
import com.example.potla_vms.requirement.dto.RequirementSummaryResponse;
import com.example.potla_vms.requirement.entity.ApprovalLevel;
import com.example.potla_vms.requirement.entity.ApprovalStatus;
import com.example.potla_vms.requirement.entity.ApproverType;
import com.example.potla_vms.requirement.entity.EmploymentType;
import com.example.potla_vms.requirement.entity.Requirement;
import com.example.potla_vms.requirement.entity.RequirementApproval;
import com.example.potla_vms.requirement.entity.RequirementHistory;
import com.example.potla_vms.requirement.entity.RequirementPriority;
import com.example.potla_vms.requirement.entity.RequirementSkill;
import com.example.potla_vms.requirement.entity.RequirementStatus;
import com.example.potla_vms.requirement.entity.WorkMode;
import com.example.potla_vms.requirement.mapper.RequirementMapper;
import com.example.potla_vms.requirement.repository.ApprovalLevelRepository;
import com.example.potla_vms.requirement.repository.RequirementApprovalRepository;
import com.example.potla_vms.requirement.repository.RequirementHistoryRepository;
import com.example.potla_vms.requirement.repository.RequirementRepository;
import com.example.potla_vms.requirement.repository.RequirementSkillRepository;
import com.example.potla_vms.requirement.service.RequirementAllocationChecker;
import com.example.potla_vms.requirement.service.RequirementNotifier;
import com.example.potla_vms.requirement.service.RequirementService;
import com.example.potla_vms.requirement.service.RequirementValidator;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

@Service
public class RequirementServiceImpl implements RequirementService {

    static final String ENTITY = "REQUIREMENT";
    private static final Set<RequirementStatus> VENDOR_VISIBLE_STATUSES =
            Set.of(RequirementStatus.OPEN, RequirementStatus.ON_HOLD, RequirementStatus.CLOSED);

    private final RequirementRepository requirementRepository;
    private final RequirementSkillRepository skillRepository;
    private final ApprovalLevelRepository levelRepository;
    private final RequirementApprovalRepository approvalRepository;
    private final RequirementHistoryRepository historyRepository;
    private final ClientRepository clientRepository;
    private final UserRepository userRepository;
    private final DocumentService documentService;
    private final AuditLogService audit;
    private final RequirementNotifier notifier;
    private final RequirementAllocationChecker allocationChecker;

    public RequirementServiceImpl(RequirementRepository requirementRepository,
                                  RequirementSkillRepository skillRepository,
                                  ApprovalLevelRepository levelRepository,
                                  RequirementApprovalRepository approvalRepository,
                                  RequirementHistoryRepository historyRepository,
                                  ClientRepository clientRepository,
                                  UserRepository userRepository,
                                  DocumentService documentService,
                                  AuditLogService audit,
                                  RequirementNotifier notifier,
                                  RequirementAllocationChecker allocationChecker) {
        this.requirementRepository = requirementRepository;
        this.skillRepository = skillRepository;
        this.levelRepository = levelRepository;
        this.approvalRepository = approvalRepository;
        this.historyRepository = historyRepository;
        this.clientRepository = clientRepository;
        this.userRepository = userRepository;
        this.documentService = documentService;
        this.audit = audit;
        this.notifier = notifier;
        this.allocationChecker = allocationChecker;
    }

    // ------------------------------------------------------------------ queries

    @Override
    @Transactional(readOnly = true)
    public PageResponse<RequirementSummaryResponse> search(String query, String status, Long clientId,
                                                           String workMode, String employmentType, String skill,
                                                           boolean pendingMyApproval, Pageable pageable) {
        Actor actor = currentActor();
        RequirementStatus statusFilter = parseEnum(status, RequirementStatus.class, "INVALID_STATUS_FILTER");
        WorkMode workModeFilter = parseEnum(workMode, WorkMode.class, "INVALID_WORK_MODE_FILTER");
        EmploymentType empTypeFilter = parseEnum(employmentType, EmploymentType.class, "INVALID_EMPLOYMENT_TYPE_FILTER");

        Set<Long> vendorAllocatedIds = null;
        if (actor.vendor()) {
            requireAuthority("REQUIREMENT_VIEW_ALLOCATED");
            vendorAllocatedIds = allocationChecker.allocatedRequirementIdsForVendor(actor.user().getId());
            if (vendorAllocatedIds.isEmpty()) {
                return PageResponse.of(Page.empty(pageable));
            }
        } else if (!actor.clientUser()) {
            requireAuthority("REQUIREMENT_VIEW");
        }

        final Set<Long> finalVendorIds = vendorAllocatedIds;
        Specification<Requirement> spec = buildSpec(actor, finalVendorIds, query, statusFilter, clientId,
                workModeFilter, empTypeFilter, skill, pendingMyApproval);

        Page<Requirement> page = requirementRepository.findAll(spec, pageable);
        List<Long> reqIds = page.getContent().stream().map(Requirement::getId).toList();
        Map<Long, List<RequirementSkill>> skillsByReq = reqIds.isEmpty() ? Map.of()
                : skillRepository.findByRequirement_IdInOrderBySkillTypeAscIdAsc(reqIds).stream()
                        .collect(Collectors.groupingBy(s -> s.getRequirement().getId()));

        return PageResponse.of(page.map(r -> RequirementMapper.toSummary(r, skillsByReq.getOrDefault(r.getId(), List.of()))));
    }

    @Override
    @Transactional(readOnly = true)
    public RequirementDashboardStatsResponse dashboardStats() {
        Actor actor = currentActor();
        if (actor.vendor()) {
            requireAuthority("REQUIREMENT_VIEW_ALLOCATED");
            Set<Long> allocatedIds = allocationChecker.allocatedRequirementIdsForVendor(actor.user().getId());
            if (allocatedIds.isEmpty()) {
                return new RequirementDashboardStatsResponse(0, 0, 0, 0, 0, 0, 0, 0);
            }
            return computeStats(actor, allocatedIds);
        }
        if (!actor.clientUser()) {
            requireAuthority("REQUIREMENT_VIEW");
        }
        return computeStats(actor, null);
    }

    @Override
    @Transactional(readOnly = true)
    public RequirementResponse get(Long id) {
        Actor actor = currentActor();
        Requirement req = findForRead(id, actor);
        return toDetail(req, actor);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RequirementApprovalResponse> approvals(Long id) {
        Actor actor = currentActor();
        findForRead(id, actor);
        return approvalRepository.findByRequirement_IdOrderByApprovalCycleDescLevelOrderAsc(id).stream()
                .map(RequirementMapper::toApproval).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RequirementHistoryResponse> history(Long id) {
        Actor actor = currentActor();
        findForRead(id, actor);
        return historyRepository.findByRequirement_IdOrderByCreatedAtDescIdDesc(id).stream()
                .map(RequirementMapper::toHistory).toList();
    }

    // ------------------------------------------------------------------ create / edit / submit

    @Override
    @Transactional
    public RequirementResponse create(RequirementRequest request) {
        Actor actor = currentActor();
        if (actor.vendor()) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "Vendors cannot create hiring requirements.");
        }

        Long targetClientId;
        if (actor.clientUser()) {
            if (request.clientId() != null && !request.clientId().equals(actor.clientId())) {
                throw new ForbiddenOperationException("ACCESS_DENIED", "You can only create requirements for your own company.");
            }
            targetClientId = actor.clientId();
        } else {
            requireAuthority("REQUIREMENT_CREATE");
            if (request.clientId() == null) {
                throw new BusinessRuleException("CLIENT_REQUIRED", "Select a client company for the requirement.");
            }
            targetClientId = request.clientId();
        }

        Client client = clientRepository.findById(targetClientId)
                .orElseThrow(() -> new ResourceNotFoundException("CLIENT_NOT_FOUND", "Client not found."));
        assertClientApproved(client); // Business Rule 3
        RequirementValidator.validate(request);

        Requirement req = new Requirement();
        req.setClient(client);
        req.setRequirementCode("TMP-" + UUID.randomUUID().toString().substring(0, 24));
        req.setStatus(RequirementStatus.DRAFT);
        applyFields(req, request);

        req = requirementRepository.save(req);
        req.setRequirementCode(formatCode(req.getId()));
        req = requirementRepository.save(req);

        replaceSkills(req, request.skills());
        recordHistory(req, "CREATED", null, RequirementStatus.DRAFT.name(), null, null, actor);
        audit.record(ENTITY, req.getId(), "CREATED", null, RequirementStatus.DRAFT.name(), req.getRequirementCode());

        if (request.submit()) {
            startApprovalWorkflow(req, actor, false);
        }
        return toDetail(req, actor);
    }

    @Override
    @Transactional
    public RequirementResponse update(Long id, RequirementRequest request) {
        Actor actor = currentActor();
        Requirement req = findForWrite(id, actor);
        assertClientApproved(req.getClient()); // Business Rule 3

        if (req.getStatus() != RequirementStatus.DRAFT && req.getStatus() != RequirementStatus.REJECTED) {
            throw new BusinessRuleException("REQUIREMENT_NOT_EDITABLE",
                    "Only Draft or Rejected requirements can be edited. Current status: " + req.getStatus().name() + ".");
        }
        RequirementValidator.validate(request);

        String changes = diffFields(req, request);
        applyFields(req, request);
        req = requirementRepository.save(req);
        replaceSkills(req, request.skills());

        recordHistory(req, "UPDATED", req.getStatus().name(), req.getStatus().name(), changes, null, actor);
        audit.record(ENTITY, req.getId(), "UPDATED", null, null, changes);

        if (request.submit()) {
            startApprovalWorkflow(req, actor, req.getStatus() == RequirementStatus.REJECTED);
        }
        return toDetail(req, actor);
    }

    @Override
    @Transactional
    public RequirementResponse submit(Long id) {
        Actor actor = currentActor();
        Requirement req = findForWrite(id, actor);
        assertClientApproved(req.getClient()); // Business Rule 3

        if (req.getStatus() != RequirementStatus.DRAFT && req.getStatus() != RequirementStatus.REJECTED) {
            throw new BusinessRuleException("INVALID_STATUS_TRANSITION",
                    "Only Draft or Rejected requirements can be submitted for approval. Current status: "
                            + req.getStatus().name() + ".");
        }
        List<RequirementSkill> skills = skillRepository.findByRequirement_IdOrderBySkillTypeAscIdAsc(req.getId());
        if (skills.stream().noneMatch(s -> s.getSkillType() == com.example.potla_vms.requirement.entity.SkillType.MANDATORY)) {
            throw new BusinessRuleException("MANDATORY_SKILL_REQUIRED", "At least one mandatory skill must be present before submitting.");
        }

        startApprovalWorkflow(req, actor, req.getStatus() == RequirementStatus.REJECTED);
        return toDetail(req, actor);
    }

    // ------------------------------------------------------------------ approval workflow

    @Override
    @Transactional
    public RequirementResponse approve(Long id, ApprovalDecisionRequest request) {
        Actor actor = currentActor();
        Requirement req = findRequirement(id);
        assertClientApproved(req.getClient());

        if (req.getStatus() != RequirementStatus.PENDING_APPROVAL) {
            throw new BusinessRuleException("INVALID_STATUS_TRANSITION",
                    "Only requirements pending approval can be approved. Current status: " + req.getStatus().name() + ".");
        }

        RequirementApproval currentStep = findCurrentPendingApproval(req);
        assertCanApproveStep(actor, req, currentStep);

        String comments = RequirementMapper.clean(request == null ? null : request.comments());
        Instant now = Instant.now();

        currentStep.setStatus(ApprovalStatus.APPROVED);
        currentStep.setDecidedBy(actor.user().getId());
        currentStep.setDecidedByName(actor.user().getFullName());
        currentStep.setDecidedByEmail(actor.user().getEmail());
        currentStep.setComments(comments);
        currentStep.setDecidedAt(now);
        approvalRepository.save(currentStep);

        int nextOrder = currentStep.getLevelOrder() + 1;
        var nextStepOpt = approvalRepository.findByRequirement_IdAndApprovalCycleAndLevelOrder(
                req.getId(), req.getApprovalCycle(), nextOrder);

        if (nextStepOpt.isPresent()) {
            RequirementApproval nextStep = nextStepOpt.get();
            nextStep.setStatus(ApprovalStatus.PENDING);
            approvalRepository.save(nextStep);

            req.setCurrentApprovalLevel(nextStep.getLevelOrder());
            requirementRepository.save(req);

            String detail = "Approved level " + currentStep.getLevelOrder() + " (" + currentStep.getLevelName()
                    + "); moved to level " + nextStep.getLevelOrder() + " (" + nextStep.getLevelName() + ")";
            recordHistory(req, "APPROVED_LEVEL", RequirementStatus.PENDING_APPROVAL.name(),
                    RequirementStatus.PENDING_APPROVAL.name(), detail, comments, actor);
            audit.record(ENTITY, req.getId(), "APPROVED_LEVEL",
                    String.valueOf(currentStep.getLevelOrder()), String.valueOf(nextStep.getLevelOrder()), comments);

            notifier.notifyPendingApprover(req, nextStep);
        } else {
            req.setStatus(RequirementStatus.OPEN);
            req.setStatusReason(null);
            req.setCurrentApprovalLevel(null);
            req.setApprovedAt(now);
            req.setApprovedBy(actor.user().getId());
            requirementRepository.save(req);

            recordHistory(req, "APPROVED", RequirementStatus.PENDING_APPROVAL.name(),
                    RequirementStatus.OPEN.name(), "Final approval completed (" + currentStep.getLevelName() + ")",
                    comments, actor);
            audit.record(ENTITY, req.getId(), "APPROVED", RequirementStatus.PENDING_APPROVAL.name(),
                    RequirementStatus.OPEN.name(), comments);

            notifier.notifyApproved(req);
        }
        return toDetail(req, actor);
    }

    @Override
    @Transactional
    public RequirementResponse reject(Long id, ApprovalDecisionRequest request) {
        Actor actor = currentActor();
        Requirement req = findRequirement(id);

        if (req.getStatus() != RequirementStatus.PENDING_APPROVAL) {
            throw new BusinessRuleException("INVALID_STATUS_TRANSITION",
                    "Only requirements pending approval can be rejected. Current status: " + req.getStatus().name() + ".");
        }

        RequirementApproval currentStep = findCurrentPendingApproval(req);
        assertCanApproveStep(actor, req, currentStep);

        String comments = RequirementMapper.clean(request == null ? null : request.comments());
        if (comments == null || comments.length() < 5) {
            throw new BusinessRuleException("REJECTION_COMMENT_REQUIRED",
                    "Provide a rejection comment of at least 5 characters.");
        }

        Instant now = Instant.now();
        currentStep.setStatus(ApprovalStatus.REJECTED);
        currentStep.setDecidedBy(actor.user().getId());
        currentStep.setDecidedByName(actor.user().getFullName());
        currentStep.setDecidedByEmail(actor.user().getEmail());
        currentStep.setComments(comments);
        currentStep.setDecidedAt(now);
        approvalRepository.save(currentStep);

        List<RequirementApproval> waiting = approvalRepository.findByRequirement_IdAndApprovalCycleAndStatus(
                req.getId(), req.getApprovalCycle(), ApprovalStatus.WAITING);
        for (RequirementApproval w : waiting) {
            w.setStatus(ApprovalStatus.CANCELLED);
            approvalRepository.save(w);
        }

        req.setStatus(RequirementStatus.REJECTED);
        req.setStatusReason(comments);
        req.setCurrentApprovalLevel(null);
        requirementRepository.save(req);

        recordHistory(req, "REJECTED", RequirementStatus.PENDING_APPROVAL.name(), RequirementStatus.REJECTED.name(),
                "Rejected at level " + currentStep.getLevelOrder() + " (" + currentStep.getLevelName() + ")",
                comments, actor);
        audit.record(ENTITY, req.getId(), "REJECTED", RequirementStatus.PENDING_APPROVAL.name(),
                RequirementStatus.REJECTED.name(), comments);

        notifier.notifyRejected(req, comments);
        return toDetail(req, actor);
    }

    // ------------------------------------------------------------------ hold / reopen / close

    @Override
    @Transactional
    public RequirementResponse hold(Long id, RequirementStatusChangeRequest request) {
        Actor actor = currentActor();
        Requirement req = findForStatusChange(id, actor);
        assertClientApproved(req.getClient());

        if (req.getStatus() != RequirementStatus.OPEN) {
            throw new BusinessRuleException("INVALID_STATUS_TRANSITION",
                    "Only Open requirements can be put on hold. Current status: " + req.getStatus().name() + ".");
        }

        String reason = request.reason().trim();
        req.setStatus(RequirementStatus.ON_HOLD);
        req.setStatusReason(reason);
        requirementRepository.save(req);

        recordHistory(req, "PUT_ON_HOLD", RequirementStatus.OPEN.name(), RequirementStatus.ON_HOLD.name(),
                null, reason, actor);
        audit.record(ENTITY, req.getId(), "PUT_ON_HOLD", RequirementStatus.OPEN.name(),
                RequirementStatus.ON_HOLD.name(), reason);
        notifier.notifyStatusChange(req, "REQUIREMENT_ON_HOLD", "Requirement put on hold",
                req.getRequirementCode() + " · " + req.getTitle() + " was put on hold. Reason: " + reason);
        return toDetail(req, actor);
    }

    @Override
    @Transactional
    public RequirementResponse reopen(Long id, String reason) {
        Actor actor = currentActor();
        Requirement req = findForStatusChange(id, actor);
        assertClientApproved(req.getClient()); // Business Rule 3

        if (req.getStatus() != RequirementStatus.ON_HOLD && req.getStatus() != RequirementStatus.CLOSED) {
            throw new BusinessRuleException("INVALID_STATUS_TRANSITION",
                    "Only On Hold or Closed requirements can be reopened. Current status: " + req.getStatus().name() + ".");
        }
        // Business Rule 5: a requirement can never become Open unless approval was completed.
        if (req.getApprovedAt() == null) {
            throw new BusinessRuleException("APPROVAL_REQUIRED",
                    "A requirement must complete approval before it can be opened.");
        }

        RequirementStatus previous = req.getStatus();
        String cleanedReason = RequirementMapper.clean(reason);
        req.setStatus(RequirementStatus.OPEN);
        req.setStatusReason(cleanedReason);
        req.setClosedAt(null);
        req.setClosedBy(null);
        requirementRepository.save(req);

        recordHistory(req, "REOPENED", previous.name(), RequirementStatus.OPEN.name(), null, cleanedReason, actor);
        audit.record(ENTITY, req.getId(), "REOPENED", previous.name(), RequirementStatus.OPEN.name(), cleanedReason);
        notifier.notifyStatusChange(req, "REQUIREMENT_REOPENED", "Requirement reopened",
                req.getRequirementCode() + " · " + req.getTitle() + " has been reopened and is Open.");
        return toDetail(req, actor);
    }

    @Override
    @Transactional
    public RequirementResponse close(Long id, RequirementStatusChangeRequest request) {
        Actor actor = currentActor();
        Requirement req = findForStatusChange(id, actor);

        if (req.getStatus() != RequirementStatus.OPEN && req.getStatus() != RequirementStatus.ON_HOLD) {
            throw new BusinessRuleException("INVALID_STATUS_TRANSITION",
                    "Only Open or On Hold requirements can be closed. Current status: " + req.getStatus().name() + ".");
        }

        RequirementStatus previous = req.getStatus();
        String reason = request.reason().trim();
        req.setStatus(RequirementStatus.CLOSED);
        req.setStatusReason(reason);
        req.setClosedAt(Instant.now());
        req.setClosedBy(actor.user().getId());
        requirementRepository.save(req);

        recordHistory(req, "CLOSED", previous.name(), RequirementStatus.CLOSED.name(), null, reason, actor);
        audit.record(ENTITY, req.getId(), "CLOSED", previous.name(), RequirementStatus.CLOSED.name(), reason);
        notifier.notifyStatusChange(req, "REQUIREMENT_CLOSED", "Requirement closed",
                req.getRequirementCode() + " · " + req.getTitle() + " has been closed. Reason: " + reason);
        return toDetail(req, actor);
    }

    // ------------------------------------------------------------------ attachments

    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponse> listAttachments(Long id) {
        Actor actor = currentActor();
        findForRead(id, actor);
        return documentService.list(ENTITY, id);
    }

    @Override
    @Transactional
    public DocumentResponse uploadAttachment(Long id, MultipartFile file, String documentType, String description) {
        Actor actor = currentActor();
        Requirement req = findForWrite(id, actor);
        assertClientApproved(req.getClient());
        if (req.getStatus() == RequirementStatus.CLOSED) {
            throw new BusinessRuleException("REQUIREMENT_CLOSED", "Attachments cannot be modified on a closed requirement.");
        }
        String type = documentType == null || documentType.isBlank() ? "JOB_DESCRIPTION" : documentType;
        DocumentResponse doc = documentService.upload(ENTITY, req.getId(), type, file, description,
                actor.user().getId(), actor.user().getEmail());
        recordHistory(req, "ATTACHMENT_ADDED", req.getStatus().name(), req.getStatus().name(),
                doc.fileName(), description, actor);
        return doc;
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentService.Download downloadAttachment(Long id, Long documentId) {
        Actor actor = currentActor();
        findForRead(id, actor);
        return documentService.download(ENTITY, id, documentId);
    }

    @Override
    @Transactional
    public void deleteAttachment(Long id, Long documentId) {
        Actor actor = currentActor();
        Requirement req = findForWrite(id, actor);
        if (req.getStatus() != RequirementStatus.DRAFT && req.getStatus() != RequirementStatus.REJECTED) {
            throw new BusinessRuleException("ATTACHMENT_LOCKED",
                    "Attachments can only be deleted while the requirement is Draft or Rejected.");
        }
        DocumentResponse target = documentService.list(ENTITY, id).stream()
                .filter(d -> d.id().equals(documentId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("DOCUMENT_NOT_FOUND", "Attachment not found."));
        documentService.delete(ENTITY, id, documentId);
        recordHistory(req, "ATTACHMENT_REMOVED", req.getStatus().name(), req.getStatus().name(),
                target.fileName(), null, actor);
    }

    // ------------------------------------------------------------------ workflow & helpers

    private void startApprovalWorkflow(Requirement req, Actor actor, boolean resubmission) {
        RequirementStatus previous = req.getStatus();
        List<ApprovalLevel> levels = resolveApprovalLevels(req.getClient().getId());

        int nextCycle = req.getApprovalCycle() + 1;
        Instant now = Instant.now();

        req.setApprovalCycle(nextCycle);
        req.setTotalApprovalLevels(levels.size());
        req.setCurrentApprovalLevel(1);
        req.setStatus(RequirementStatus.PENDING_APPROVAL);
        req.setStatusReason(null);
        req.setSubmittedAt(now);
        req.setSubmittedBy(actor.user().getId());
        req.setApprovedAt(null);
        req.setApprovedBy(null);
        requirementRepository.save(req);

        RequirementApproval firstStep = null;
        int order = 1;
        for (ApprovalLevel lvl : levels) {
            RequirementApproval ra = new RequirementApproval();
            ra.setRequirement(req);
            ra.setApprovalCycle(nextCycle);
            ra.setLevelOrder(order);
            ra.setLevelName(lvl.getLevelName());
            ra.setApproverType(lvl.getApproverType());
            ra.setAssignedApproverId(lvl.getApproverUserId());
            ra.setStatus(order == 1 ? ApprovalStatus.PENDING : ApprovalStatus.WAITING);
            ra.setCreatedAt(now);
            ra = approvalRepository.save(ra);
            if (order == 1) {
                firstStep = ra;
            }
            order++;
        }

        String action = resubmission ? "RESUBMITTED" : "SUBMITTED";
        recordHistory(req, action, previous.name(), RequirementStatus.PENDING_APPROVAL.name(),
                "Approval workflow started (" + levels.size() + " level" + (levels.size() > 1 ? "s" : "") + ")",
                null, actor);
        audit.record(ENTITY, req.getId(), action, previous.name(), RequirementStatus.PENDING_APPROVAL.name(),
                "Cycle " + nextCycle);

        if (firstStep != null) {
            notifier.notifyPendingApprover(req, firstStep);
        }
    }

    private List<ApprovalLevel> resolveApprovalLevels(Long clientId) {
        List<ApprovalLevel> levels = levelRepository.findByClientIdAndActiveTrueOrderByLevelOrderAsc(clientId);
        if (levels.isEmpty()) {
            levels = levelRepository.findByClientIdIsNullAndActiveTrueOrderByLevelOrderAsc();
        }
        if (levels.isEmpty()) {
            ApprovalLevel fallback = new ApprovalLevel();
            fallback.setLevelOrder(1);
            fallback.setLevelName("Super Admin Approval");
            fallback.setApproverType(ApproverType.SUPER_ADMIN);
            fallback.setActive(true);
            return List.of(fallback);
        }
        return levels;
    }

    private RequirementApproval findCurrentPendingApproval(Requirement req) {
        Integer level = req.getCurrentApprovalLevel();
        if (level == null) {
            throw new BusinessRuleException("APPROVAL_STEP_NOT_FOUND", "No active approval level for this requirement.");
        }
        return approvalRepository.findByRequirement_IdAndApprovalCycleAndLevelOrder(req.getId(), req.getApprovalCycle(), level)
                .filter(a -> a.getStatus() == ApprovalStatus.PENDING)
                .orElseThrow(() -> new BusinessRuleException("APPROVAL_STEP_NOT_FOUND",
                        "No pending approval record found for level " + level + "."));
    }

    private boolean canApproveStep(Actor actor, Requirement req, RequirementApproval step) {
        if (step == null || step.getStatus() != ApprovalStatus.PENDING || req.getStatus() != RequirementStatus.PENDING_APPROVAL) {
            return false;
        }
        if (actor.vendor()) {
            return false;
        }
        return switch (step.getApproverType()) {
            case SUPER_ADMIN -> actor.staff() && SecurityUtils.hasAuthority("REQUIREMENT_APPROVE");
            case CLIENT_ADMIN -> actor.clientUser()
                    && req.getClient().getId().equals(actor.clientId())
                    && actor.user().isClientAdmin();
            case CLIENT_USER -> actor.clientUser()
                    && req.getClient().getId().equals(actor.clientId())
                    && Objects.equals(actor.user().getId(), step.getAssignedApproverId());
        };
    }

    private void assertCanApproveStep(Actor actor, Requirement req, RequirementApproval step) {
        if (!canApproveStep(actor, req, step)) {
            throw new ForbiddenOperationException("APPROVAL_NOT_AUTHORIZED",
                    "You are not authorized to approve or reject level " + step.getLevelOrder()
                            + " (" + step.getLevelName() + ").");
        }
    }

    private static void assertClientApproved(Client client) {
        if (client.getStatus() != ClientStatus.APPROVED) {
            throw new BusinessRuleException("CLIENT_NOT_APPROVED",
                    "Only approved clients may create or manage active hiring requirements. Current client status: "
                            + client.getStatus().name() + ".");
        }
    }

    private void applyFields(Requirement req, RequirementRequest r) {
        req.setTitle(r.title().trim());
        req.setDepartment(RequirementMapper.clean(r.department()));
        req.setJobDescription(r.jobDescription().trim());
        req.setResponsibilities(RequirementMapper.clean(r.responsibilities()));
        req.setEducationRequirement(RequirementMapper.clean(r.educationRequirement()));
        req.setCertifications(RequirementMapper.clean(r.certifications()));
        req.setMinExperienceYears(r.minExperienceYears());
        req.setMaxExperienceYears(r.maxExperienceYears());
        req.setLocation(r.location().trim());
        req.setWorkMode(r.workMode());
        req.setEmploymentType(r.employmentType());
        req.setMinCtc(r.minCtc());
        req.setMaxCtc(r.maxCtc());
        req.setCurrency(r.currency() == null || r.currency().isBlank() ? "INR" : r.currency().trim().toUpperCase(Locale.ROOT));
        req.setOpenings(r.openings());
        req.setNoticePeriodDays(r.noticePeriodDays());
        req.setPriority(r.priority() == null ? RequirementPriority.MEDIUM : r.priority());
        req.setTargetDate(r.targetDate());
    }

    private void replaceSkills(Requirement req, List<RequirementSkillRequest> requests) {
        skillRepository.deleteByRequirement_Id(req.getId());
        skillRepository.flush();
        for (RequirementSkillRequest s : requests) {
            RequirementSkill entity = new RequirementSkill();
            entity.setRequirement(req);
            entity.setSkillName(s.skillName().trim());
            entity.setSkillType(s.skillType());
            entity.setMinYears(s.minYears());
            entity.setProficiencyLevel(s.proficiencyLevel());
            skillRepository.save(entity);
        }
    }

    private void recordHistory(Requirement req, String action, String oldStatus, String newStatus,
                               String fieldChanges, String comments, Actor actor) {
        RequirementHistory h = new RequirementHistory();
        h.setRequirement(req);
        h.setAction(action);
        h.setOldStatus(oldStatus);
        h.setNewStatus(newStatus);
        h.setFieldChanges(fieldChanges);
        h.setComments(comments);
        h.setPerformedBy(actor.user().getId());
        h.setPerformedByName(actor.user().getFullName());
        h.setPerformedByEmail(actor.user().getEmail());
        h.setCreatedAt(Instant.now());
        historyRepository.save(h);
    }

    private static String diffFields(Requirement oldReq, RequirementRequest next) {
        List<String> changed = new ArrayList<>();
        if (!Objects.equals(oldReq.getTitle(), next.title().trim())) changed.add("title");
        if (!Objects.equals(oldReq.getLocation(), next.location().trim())) changed.add("location");
        if (oldReq.getWorkMode() != next.workMode()) changed.add("workMode");
        if (oldReq.getEmploymentType() != next.employmentType()) changed.add("employmentType");
        if (oldReq.getMinExperienceYears().compareTo(next.minExperienceYears()) != 0
                || oldReq.getMaxExperienceYears().compareTo(next.maxExperienceYears()) != 0) changed.add("experience");
        if (oldReq.getMinCtc().compareTo(next.minCtc()) != 0
                || oldReq.getMaxCtc().compareTo(next.maxCtc()) != 0) changed.add("budget");
        if (oldReq.getOpenings() != next.openings()) changed.add("openings");
        if (oldReq.getNoticePeriodDays() != next.noticePeriodDays()) changed.add("noticePeriod");
        if (!Objects.equals(oldReq.getJobDescription(), next.jobDescription().trim())) changed.add("jobDescription");
        changed.add("skills");
        return String.join(", ", changed);
    }

    private RequirementResponse toDetail(Requirement r, Actor actor) {
        List<RequirementSkill> skills = skillRepository.findByRequirement_IdOrderBySkillTypeAscIdAsc(r.getId());
        List<RequirementApproval> approvals = approvalRepository.findByRequirement_IdOrderByApprovalCycleDescLevelOrderAsc(r.getId());
        List<DocumentResponse> attachments = documentService.list(ENTITY, r.getId());

        RequirementApproval currentPending = r.getStatus() == RequirementStatus.PENDING_APPROVAL && r.getCurrentApprovalLevel() != null
                ? approvals.stream()
                        .filter(a -> a.getApprovalCycle() == r.getApprovalCycle()
                                && a.getLevelOrder() == r.getCurrentApprovalLevel()
                                && a.getStatus() == ApprovalStatus.PENDING)
                        .findFirst().orElse(null)
                : null;

        boolean canWrite = !actor.vendor() && (actor.clientUser()
                ? r.getClient().getId().equals(actor.clientId())
                : SecurityUtils.hasAuthority("REQUIREMENT_CREATE"));
        boolean canStatus = !actor.vendor() && (actor.clientUser()
                ? r.getClient().getId().equals(actor.clientId())
                : SecurityUtils.hasAuthority("REQUIREMENT_STATUS"));
        boolean clientApproved = r.getClient().getStatus() == ClientStatus.APPROVED;

        boolean canEdit = canWrite && clientApproved
                && (r.getStatus() == RequirementStatus.DRAFT || r.getStatus() == RequirementStatus.REJECTED);
        boolean canSubmit = canEdit;
        boolean canApprove = clientApproved && canApproveStep(actor, r, currentPending);
        boolean canHold = canStatus && clientApproved && r.getStatus() == RequirementStatus.OPEN;
        boolean canReopen = canStatus && clientApproved && r.getApprovedAt() != null
                && (r.getStatus() == RequirementStatus.ON_HOLD || r.getStatus() == RequirementStatus.CLOSED);
        boolean canClose = canStatus && (r.getStatus() == RequirementStatus.OPEN || r.getStatus() == RequirementStatus.ON_HOLD);

        return RequirementMapper.toDetail(r, skills, approvals, attachments,
                canEdit, canSubmit, canApprove, canHold, canReopen, canClose);
    }

    private RequirementDashboardStatsResponse computeStats(Actor actor, Set<Long> vendorAllocatedIds) {
        long total = countWith(actor, vendorAllocatedIds, null, false);
        long draft = actor.vendor() ? 0 : countWith(actor, vendorAllocatedIds, RequirementStatus.DRAFT, false);
        long pending = actor.vendor() ? 0 : countWith(actor, vendorAllocatedIds, RequirementStatus.PENDING_APPROVAL, false);
        long open = countWith(actor, vendorAllocatedIds, RequirementStatus.OPEN, false);
        long onHold = countWith(actor, vendorAllocatedIds, RequirementStatus.ON_HOLD, false);
        long closed = countWith(actor, vendorAllocatedIds, RequirementStatus.CLOSED, false);
        long rejected = actor.vendor() ? 0 : countWith(actor, vendorAllocatedIds, RequirementStatus.REJECTED, false);
        long awaitingMyApproval = actor.vendor() ? 0
                : countWith(actor, null, RequirementStatus.PENDING_APPROVAL, true);
        return new RequirementDashboardStatsResponse(total, draft, pending, open, onHold, closed, rejected, awaitingMyApproval);
    }

    private long countWith(Actor actor, Set<Long> vendorAllocatedIds, RequirementStatus status, boolean pendingMyApproval) {
        return requirementRepository.count(buildSpec(actor, vendorAllocatedIds, null, status, null,
                null, null, null, pendingMyApproval));
    }

    private Specification<Requirement> buildSpec(Actor actor, Set<Long> vendorAllocatedIds,
                                                 String query, RequirementStatus statusFilter, Long clientId,
                                                 WorkMode workModeFilter, EmploymentType empTypeFilter,
                                                 String skill, boolean pendingMyApproval) {
        return (root, q, cb) -> {
            List<Predicate> p = new ArrayList<>();

            if (actor.clientUser()) {
                p.add(cb.equal(root.get("client").get("id"), actor.clientId()));
            } else if (actor.vendor()) {
                p.add(root.get("id").in(vendorAllocatedIds));
                p.add(root.get("status").in(VENDOR_VISIBLE_STATUSES));
            } else if (clientId != null) {
                p.add(cb.equal(root.get("client").get("id"), clientId));
            }

            if (query != null && !query.isBlank()) {
                String like = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("requirementCode")), like),
                        cb.like(cb.lower(root.get("location")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("department"), "")), like),
                        cb.like(cb.lower(root.get("client").get("companyName")), like)));
            }
            if (statusFilter != null) {
                p.add(cb.equal(root.get("status"), statusFilter));
            }
            if (workModeFilter != null) {
                p.add(cb.equal(root.get("workMode"), workModeFilter));
            }
            if (empTypeFilter != null) {
                p.add(cb.equal(root.get("employmentType"), empTypeFilter));
            }
            if (skill != null && !skill.isBlank()) {
                Subquery<Long> sq = q.subquery(Long.class);
                Root<RequirementSkill> sRoot = sq.from(RequirementSkill.class);
                sq.select(sRoot.get("requirement").get("id"));
                sq.where(
                        cb.equal(sRoot.get("requirement").get("id"), root.get("id")),
                        cb.like(cb.lower(sRoot.get("skillName")), "%" + skill.trim().toLowerCase(Locale.ROOT) + "%"));
                p.add(cb.exists(sq));
            }
            if (pendingMyApproval) {
                p.add(cb.equal(root.get("status"), RequirementStatus.PENDING_APPROVAL));
                Subquery<Long> aq = q.subquery(Long.class);
                Root<RequirementApproval> aRoot = aq.from(RequirementApproval.class);
                aq.select(aRoot.get("requirement").get("id"));

                List<Predicate> ap = new ArrayList<>();
                ap.add(cb.equal(aRoot.get("requirement").get("id"), root.get("id")));
                ap.add(cb.equal(aRoot.get("approvalCycle"), root.get("approvalCycle")));
                ap.add(cb.equal(aRoot.get("levelOrder"), root.get("currentApprovalLevel")));
                ap.add(cb.equal(aRoot.get("status"), ApprovalStatus.PENDING));

                if (actor.staff() && SecurityUtils.hasAuthority("REQUIREMENT_APPROVE")) {
                    ap.add(cb.equal(aRoot.get("approverType"), ApproverType.SUPER_ADMIN));
                } else if (actor.clientUser()) {
                    if (actor.user().isClientAdmin()) {
                        ap.add(cb.or(
                                cb.equal(aRoot.get("approverType"), ApproverType.CLIENT_ADMIN),
                                cb.and(cb.equal(aRoot.get("approverType"), ApproverType.CLIENT_USER),
                                        cb.equal(aRoot.get("assignedApproverId"), actor.user().getId()))));
                    } else {
                        ap.add(cb.and(cb.equal(aRoot.get("approverType"), ApproverType.CLIENT_USER),
                                cb.equal(aRoot.get("assignedApproverId"), actor.user().getId())));
                    }
                } else {
                    ap.add(cb.disjunction());
                }
                aq.where(ap.toArray(new Predicate[0]));
                p.add(cb.exists(aq));
            }

            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    private Requirement findRequirement(Long id) {
        return requirementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("REQUIREMENT_NOT_FOUND", "Requirement not found."));
    }

    private Requirement findForRead(Long id, Actor actor) {
        Requirement req = findRequirement(id);
        if (actor.clientUser()) {
            if (!req.getClient().getId().equals(actor.clientId())) {
                throw new ForbiddenOperationException("ACCESS_DENIED", "You can only access your own company's requirements.");
            }
            return req;
        }
        if (actor.vendor()) {
            requireAuthority("REQUIREMENT_VIEW_ALLOCATED");
            if (!VENDOR_VISIBLE_STATUSES.contains(req.getStatus())
                    || !allocationChecker.isAllocatedToVendor(req.getId(), actor.user().getId())) {
                throw new ForbiddenOperationException("ACCESS_DENIED", "You can only view requirements allocated to you.");
            }
            return req;
        }
        requireAuthority("REQUIREMENT_VIEW");
        return req;
    }

    private Requirement findForWrite(Long id, Actor actor) {
        Requirement req = findRequirement(id);
        if (actor.vendor()) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "Vendors cannot modify requirements.");
        }
        if (actor.clientUser()) {
            if (!req.getClient().getId().equals(actor.clientId())) {
                throw new ForbiddenOperationException("ACCESS_DENIED", "You can only modify your own company's requirements.");
            }
            return req;
        }
        requireAuthority("REQUIREMENT_CREATE");
        return req;
    }

    private Requirement findForStatusChange(Long id, Actor actor) {
        Requirement req = findRequirement(id);
        if (actor.vendor()) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "Vendors cannot change requirement status.");
        }
        if (actor.clientUser()) {
            if (!req.getClient().getId().equals(actor.clientId())) {
                throw new ForbiddenOperationException("ACCESS_DENIED", "You can only manage your own company's requirements.");
            }
            return req;
        }
        requireAuthority("REQUIREMENT_STATUS");
        return req;
    }

    private Actor currentActor() {
        Long userId = SecurityUtils.requireCurrentUser().userId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ForbiddenOperationException("ACCESS_DENIED", "Access denied."));
        boolean clientUser = user.getClientId() != null;
        boolean vendor = !clientUser && RoleNames.VENDOR.equals(user.getRole().getName());
        return new Actor(user, clientUser, vendor);
    }

    private static void requireAuthority(String authority) {
        if (!SecurityUtils.hasAuthority(authority)) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "You do not have permission to perform this action.");
        }
    }

    private static String formatCode(Long id) {
        return String.format("REQ-%d-%05d", Year.now().getValue(), id);
    }

    private static <E extends Enum<E>> E parseEnum(String raw, Class<E> enumType, String errorCode) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(enumType, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException(errorCode, "Invalid value for " + enumType.getSimpleName() + ": " + raw);
        }
    }

    private record Actor(User user, boolean clientUser, boolean vendor) {
        boolean staff() {
            return !clientUser && !vendor;
        }

        Long clientId() {
            return user.getClientId();
        }
    }
}
