package com.vms.requirement;

import com.vms.audit.AuditLogService;
import com.vms.notification.NotificationService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RequirementService {

    private final RequirementRepository requirementRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public RequirementService(RequirementRepository requirementRepository,
                              AuditLogService auditLogService,
                              NotificationService notificationService) {
        this.requirementRepository = requirementRepository;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    public List<Requirement> getAllRequirements() {
        return requirementRepository.findAll();
    }

    public Requirement getRequirementById(Long id) {
        return requirementRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Requirement not found with id: " + id));
    }

    public List<Requirement> getRequirementsByClientId(Long clientId) {
        return requirementRepository.findByClientId(clientId);
    }

    public Requirement createRequirement(Requirement requirement, String performedBy) {
        if (requirement.getMinBudget() != null && requirement.getMaxBudget() != null
                && requirement.getMinBudget() > requirement.getMaxBudget()) {
            throw new IllegalArgumentException("Minimum budget cannot exceed maximum budget");
        }
        if (requirement.getMinExperience() != null && requirement.getMaxExperience() != null
                && requirement.getMinExperience() > requirement.getMaxExperience()) {
            throw new IllegalArgumentException("Minimum experience cannot exceed maximum experience");
        }

        requirement.setStatus(RequirementStatus.PENDING_APPROVAL);
        Requirement saved = requirementRepository.save(requirement);

        auditLogService.log("REQUIREMENT_CREATED", "Requirement", saved.getId(), performedBy,
                "Created requirement: " + saved.getTitle() + " for client: " + saved.getClientName());
        notificationService.notifyRole("SUPER_ADMIN", "New Requirement for Approval",
                "Client " + saved.getClientName() + " created requirement: " + saved.getTitle());

        return saved;
    }

    public Requirement updateStatus(Long id, RequirementStatus status, String reason, String performedBy) {
        Requirement requirement = getRequirementById(id);
        requirement.setStatus(status);
        if (status == RequirementStatus.REJECTED) {
            requirement.setRejectionReason(reason);
        }
        Requirement updated = requirementRepository.save(requirement);

        auditLogService.log("REQUIREMENT_STATUS_UPDATED", "Requirement", updated.getId(), performedBy,
                "Status changed to " + status + (reason != null ? " Reason: " + reason : ""));
        notificationService.notifyRole("CLIENT_ADMIN", "Requirement Status Updated",
                "Requirement " + updated.getTitle() + " is now " + status);

        return updated;
    }
}
