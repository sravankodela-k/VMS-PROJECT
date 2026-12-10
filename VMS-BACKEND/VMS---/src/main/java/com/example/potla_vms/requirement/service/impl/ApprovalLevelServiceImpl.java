package com.example.potla_vms.requirement.service.impl;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.client.repository.ClientRepository;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.security.SecurityUtils;
import com.example.potla_vms.requirement.dto.ApprovalLevelItemRequest;
import com.example.potla_vms.requirement.dto.ApprovalLevelResponse;
import com.example.potla_vms.requirement.dto.ApprovalWorkflowRequest;
import com.example.potla_vms.requirement.entity.ApprovalLevel;
import com.example.potla_vms.requirement.entity.ApproverType;
import com.example.potla_vms.requirement.repository.ApprovalLevelRepository;
import com.example.potla_vms.requirement.service.ApprovalLevelService;

@Service
public class ApprovalLevelServiceImpl implements ApprovalLevelService {

    private final ApprovalLevelRepository levelRepository;
    private final ClientRepository clientRepository;
    private final UserRepository userRepository;
    private final AuditLogService audit;

    public ApprovalLevelServiceImpl(ApprovalLevelRepository levelRepository, ClientRepository clientRepository,
                                    UserRepository userRepository, AuditLogService audit) {
        this.levelRepository = levelRepository;
        this.clientRepository = clientRepository;
        this.userRepository = userRepository;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApprovalLevelResponse> listDefault() {
        return toResponses(levelRepository.findByClientIdIsNullOrderByLevelOrderAsc());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApprovalLevelResponse> listForClient(Long clientId) {
        requireClientExists(clientId);
        return toResponses(levelRepository.findByClientIdOrderByLevelOrderAsc(clientId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApprovalLevelResponse> effectiveForClient(Long clientId) {
        User current = userRepository.findById(SecurityUtils.requireCurrentUser().userId())
                .orElseThrow(() -> new ForbiddenOperationException("ACCESS_DENIED", "Access denied."));
        Long targetClientId;
        if (current.getClientId() != null) {
            if (clientId != null && !clientId.equals(current.getClientId())) {
                throw new ForbiddenOperationException("ACCESS_DENIED", "You can only view your own company's approval workflow.");
            }
            targetClientId = current.getClientId();
        } else {
            if (!SecurityUtils.hasAuthority("REQUIREMENT_VIEW") && !SecurityUtils.hasAuthority("APPROVAL_CONFIG_MANAGE")) {
                throw new ForbiddenOperationException("ACCESS_DENIED", "You do not have permission to view approval workflows.");
            }
            targetClientId = clientId;
        }

        if (targetClientId != null) {
            List<ApprovalLevel> custom = levelRepository.findByClientIdAndActiveTrueOrderByLevelOrderAsc(targetClientId);
            if (!custom.isEmpty()) {
                return toResponses(custom);
            }
        }
        return toResponses(levelRepository.findByClientIdIsNullAndActiveTrueOrderByLevelOrderAsc());
    }

    @Override
    @Transactional
    public List<ApprovalLevelResponse> saveWorkflow(ApprovalWorkflowRequest request) {
        Long clientId = request.clientId();
        if (clientId != null) {
            requireClientExists(clientId);
        }

        List<ApprovalLevelItemRequest> sorted = request.levels().stream()
                .sorted(Comparator.comparingInt(ApprovalLevelItemRequest::levelOrder))
                .toList();

        Set<Integer> seenOrders = new HashSet<>();
        for (ApprovalLevelItemRequest item : sorted) {
            if (!seenOrders.add(item.levelOrder())) {
                throw new BusinessRuleException("DUPLICATE_LEVEL_ORDER",
                        "Duplicate approval level order: " + item.levelOrder() + ".");
            }
            if (item.approverType() == ApproverType.CLIENT_USER) {
                if (clientId == null) {
                    throw new BusinessRuleException("CLIENT_REQUIRED_FOR_USER_APPROVER",
                            "Specific client user approvers can only be configured on a client-specific workflow.");
                }
                if (item.approverUserId() == null) {
                    throw new BusinessRuleException("APPROVER_USER_REQUIRED",
                            "Select a client user for level " + item.levelOrder() + ".");
                }
                User approver = userRepository.findByIdAndClientId(item.approverUserId(), clientId)
                        .orElseThrow(() -> new BusinessRuleException("INVALID_APPROVER_USER",
                                "Approver user must belong to the selected client company."));
                if (approver.getStatus() != UserStatus.ACTIVE) {
                    throw new BusinessRuleException("INACTIVE_APPROVER_USER",
                            "Approver user " + approver.getEmail() + " is not active.");
                }
            }
        }

        if (clientId == null) {
            levelRepository.deleteByClientIdIsNull();
        } else {
            levelRepository.deleteByClientId(clientId);
        }
        levelRepository.flush();

        int order = 1;
        List<ApprovalLevel> saved = new java.util.ArrayList<>();
        for (ApprovalLevelItemRequest item : sorted) {
            ApprovalLevel level = new ApprovalLevel();
            level.setClientId(clientId);
            level.setLevelOrder(order++);
            level.setLevelName(item.levelName().trim());
            level.setApproverType(item.approverType());
            level.setApproverUserId(item.approverType() == ApproverType.CLIENT_USER ? item.approverUserId() : null);
            level.setActive(true);
            saved.add(levelRepository.save(level));
        }

        audit.record("APPROVAL_WORKFLOW", clientId == null ? 0L : clientId, "WORKFLOW_UPDATED",
                null, saved.size() + " levels", clientId == null ? "Platform default" : "Client " + clientId);
        return toResponses(saved);
    }

    @Override
    @Transactional
    public void resetClientToDefault(Long clientId) {
        requireClientExists(clientId);
        levelRepository.deleteByClientId(clientId);
        audit.record("APPROVAL_WORKFLOW", clientId, "WORKFLOW_RESET_TO_DEFAULT", null, null, null);
    }

    private void requireClientExists(Long clientId) {
        if (!clientRepository.existsById(clientId)) {
            throw new ResourceNotFoundException("CLIENT_NOT_FOUND", "Client not found.");
        }
    }

    private List<ApprovalLevelResponse> toResponses(List<ApprovalLevel> levels) {
        List<Long> userIds = levels.stream()
                .map(ApprovalLevel::getApproverUserId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, User> users = new HashMap<>();
        if (!userIds.isEmpty()) {
            userRepository.findAllById(userIds).forEach(u -> users.put(u.getId(), u));
        }
        return levels.stream().map(l -> {
            User u = l.getApproverUserId() == null ? null : users.get(l.getApproverUserId());
            return new ApprovalLevelResponse(
                    l.getId(),
                    l.getClientId(),
                    l.getLevelOrder(),
                    l.getLevelName(),
                    l.getApproverType().name(),
                    l.getApproverUserId(),
                    u == null ? null : u.getFullName(),
                    u == null ? null : u.getEmail(),
                    l.isActive());
        }).toList();
    }
}
