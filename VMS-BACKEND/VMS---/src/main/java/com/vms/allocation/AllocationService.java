package com.vms.allocation;

import com.vms.audit.AuditLogService;
import com.vms.notification.NotificationService;
import com.vms.requirement.Requirement;
import com.vms.requirement.RequirementRepository;
import com.vms.requirement.RequirementStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AllocationService {

    private final AllocationRepository allocationRepository;
    private final RequirementRepository requirementRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public AllocationService(AllocationRepository allocationRepository,
                             RequirementRepository requirementRepository,
                             AuditLogService auditLogService,
                             NotificationService notificationService) {
        this.allocationRepository = allocationRepository;
        this.requirementRepository = requirementRepository;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    public List<Allocation> getAllAllocations() {
        return allocationRepository.findAll();
    }

    public List<Allocation> getAllocationsByVendor(Long vendorId) {
        return allocationRepository.findByVendorId(vendorId);
    }

    public List<Allocation> getAllocationsByRequirement(Long requirementId) {
        return allocationRepository.findByRequirementId(requirementId);
    }

    public Allocation createAllocation(Allocation allocation, String performedBy) {
        Requirement requirement = requirementRepository.findById(allocation.getRequirementId())
                .orElseThrow(() -> new IllegalArgumentException("Requirement not found: " + allocation.getRequirementId()));

        if (requirement.getStatus() != RequirementStatus.APPROVED && requirement.getStatus() != RequirementStatus.ALLOCATED) {
            throw new IllegalArgumentException("Cannot allocate requirement that is not approved");
        }

        allocation.setRequirementTitle(requirement.getTitle());
        allocation.setStatus(AllocationStatus.OFFERED);
        Allocation saved = allocationRepository.save(allocation);

        // Update requirement status to ALLOCATED
        requirement.setStatus(RequirementStatus.ALLOCATED);
        requirementRepository.save(requirement);

        auditLogService.log("ALLOCATION_CREATED", "Allocation", saved.getId(), performedBy,
                "Allocated requirement: " + saved.getRequirementTitle() + " to vendor: " + saved.getVendorName());
        notificationService.notifyRole("VENDOR_ADMIN", "New Requirement Allocated",
                "Job '" + saved.getRequirementTitle() + "' has been allocated to your agency.");

        return saved;
    }

    public Allocation updateStatus(Long id, AllocationStatus status, String reason, String performedBy) {
        Allocation allocation = allocationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Allocation not found: " + id));

        allocation.setStatus(status);
        if (status == AllocationStatus.DECLINED) {
            allocation.setDeclineReason(reason);
        }

        Allocation updated = allocationRepository.save(allocation);

        auditLogService.log("ALLOCATION_STATUS_UPDATED", "Allocation", updated.getId(), performedBy,
                "Allocation status set to " + status + (reason != null ? " Reason: " + reason : ""));

        return updated;
    }
}
