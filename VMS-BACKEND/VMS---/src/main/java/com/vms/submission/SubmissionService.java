package com.vms.submission;

import com.vms.allocation.Allocation;
import com.vms.allocation.AllocationRepository;
import com.vms.allocation.AllocationStatus;
import com.vms.audit.AuditLogService;
import com.vms.candidate.Candidate;
import com.vms.candidate.CandidateRepository;
import com.vms.notification.NotificationService;
import com.vms.requirement.Requirement;
import com.vms.requirement.RequirementRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final CandidateRepository candidateRepository;
    private final RequirementRepository requirementRepository;
    private final AllocationRepository allocationRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public SubmissionService(SubmissionRepository submissionRepository,
                             CandidateRepository candidateRepository,
                             RequirementRepository requirementRepository,
                             AllocationRepository allocationRepository,
                             AuditLogService auditLogService,
                             NotificationService notificationService) {
        this.submissionRepository = submissionRepository;
        this.candidateRepository = candidateRepository;
        this.requirementRepository = requirementRepository;
        this.allocationRepository = allocationRepository;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    public List<Submission> getAllSubmissions() {
        return submissionRepository.findAll();
    }

    public List<Submission> getSubmissionsByVendor(Long vendorId) {
        return submissionRepository.findByVendorId(vendorId);
    }

    public List<Submission> getSubmissionsByRequirement(Long requirementId) {
        return submissionRepository.findByRequirementId(requirementId);
    }

    public Submission getSubmissionById(Long id) {
        return submissionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Submission not found: " + id));
    }

    public Submission createSubmission(Submission submission, String performedBy) {
        // Business Rule 9 & 10: Prevent duplicate candidate for same requirement
        if (submissionRepository.existsByCandidateIdAndRequirementId(submission.getCandidateId(), submission.getRequirementId())) {
            throw new IllegalArgumentException("Candidate is already submitted to this requirement (Rule 10)");
        }

        // Business Rule 7: Vendor can submit only against valid accepted allocations
        List<Allocation> allocations = allocationRepository.findByRequirementId(submission.getRequirementId());
        Allocation vendorAlloc = allocations.stream()
                .filter(a -> a.getVendorId().equals(submission.getVendorId()) && a.getStatus() == AllocationStatus.ACCEPTED)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No accepted allocation found for this vendor and requirement (Rule 7)"));

        // Validate deadline
        if (vendorAlloc.getSubmissionDeadline() != null && vendorAlloc.getSubmissionDeadline().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Submission deadline has passed for this allocation");
        }

        // Validate submission cap
        long currentCount = submissionRepository.countByRequirementIdAndVendorId(submission.getRequirementId(), submission.getVendorId());
        if (vendorAlloc.getSubmissionCap() != null && currentCount >= vendorAlloc.getSubmissionCap()) {
            throw new IllegalArgumentException("Vendor submission cap of " + vendorAlloc.getSubmissionCap() + " reached");
        }

        Candidate candidate = candidateRepository.findById(submission.getCandidateId())
                .orElseThrow(() -> new IllegalArgumentException("Candidate not found: " + submission.getCandidateId()));
        Requirement requirement = requirementRepository.findById(submission.getRequirementId())
                .orElseThrow(() -> new IllegalArgumentException("Requirement not found: " + submission.getRequirementId()));

        submission.setCandidateName(candidate.getFullName());
        submission.setCandidateEmail(candidate.getEmail());
        submission.setRequirementTitle(requirement.getTitle());
        submission.setStatus(SubmissionStatus.SUBMITTED);

        Submission saved = submissionRepository.save(submission);

        auditLogService.log("CANDIDATE_SUBMITTED", "Submission", saved.getId(), performedBy,
                "Candidate " + saved.getCandidateName() + " submitted to " + saved.getRequirementTitle() + " by " + saved.getVendorName());
        notificationService.notifyRole("INTERNAL_RECRUITER", "New Submission for Screening",
                "Candidate " + saved.getCandidateName() + " submitted for " + saved.getRequirementTitle());

        return saved;
    }

    public Submission updateStatus(Long id, SubmissionStatus status, String reason, String performedBy) {
        Submission submission = getSubmissionById(id);
        submission.setStatus(status);
        if (status == SubmissionStatus.REJECTED || status == SubmissionStatus.WITHDRAWN) {
            submission.setRejectionReason(reason);
        }
        Submission updated = submissionRepository.save(submission);

        auditLogService.log("SUBMISSION_STATUS_UPDATED", "Submission", updated.getId(), performedBy,
                "Status set to " + status + (reason != null ? " Reason: " + reason : ""));

        return updated;
    }
}
