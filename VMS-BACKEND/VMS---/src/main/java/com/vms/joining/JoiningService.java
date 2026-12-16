package com.vms.joining;

import com.vms.audit.AuditLogService;
import com.vms.notification.NotificationService;
import com.vms.offer.Offer;
import com.vms.offer.OfferRepository;
import com.vms.submission.Submission;
import com.vms.submission.SubmissionRepository;
import com.vms.submission.SubmissionStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class JoiningService {

    private final JoiningRepository joiningRepository;
    private final OfferRepository offerRepository;
    private final SubmissionRepository submissionRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public JoiningService(JoiningRepository joiningRepository,
                          OfferRepository offerRepository,
                          SubmissionRepository submissionRepository,
                          AuditLogService auditLogService,
                          NotificationService notificationService) {
        this.joiningRepository = joiningRepository;
        this.offerRepository = offerRepository;
        this.submissionRepository = submissionRepository;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    public List<Joining> getAllJoinings() {
        return joiningRepository.findAll();
    }

    public Joining getJoiningById(Long id) {
        return joiningRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Joining record not found: " + id));
    }

    public Joining createJoiningForOffer(Long offerId, String performedBy) {
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new IllegalArgumentException("Offer not found: " + offerId));
        Submission submission = submissionRepository.findById(offer.getSubmissionId())
                .orElseThrow(() -> new IllegalArgumentException("Submission not found"));

        Joining joining = new Joining(
                offer.getId(),
                submission.getId(),
                offer.getCandidateName(),
                offer.getClientName(),
                submission.getVendorName(),
                offer.getJoiningDate()
        );

        Joining saved = joiningRepository.save(joining);
        auditLogService.log("JOINING_INITIATED", "Joining", saved.getId(), performedBy,
                "Onboarding initiated for " + saved.getCandidateName() + " with expected date: " + saved.getExpectedJoiningDate());
        return saved;
    }

    public Joining confirmJoining(Long id, LocalDate actualDate, String bgvStatus, String notes, String performedBy) {
        Joining joining = getJoiningById(id);
        joining.setStatus(JoiningStatus.JOINED);
        joining.setActualJoiningDate(actualDate != null ? actualDate : LocalDate.now());
        if (bgvStatus != null) joining.setBgvStatus(bgvStatus);
        if (notes != null) joining.setNotes(notes);

        Joining updated = joiningRepository.save(joining);

        Submission submission = submissionRepository.findById(joining.getSubmissionId())
                .orElseThrow(() -> new IllegalArgumentException("Submission not found"));
        submission.setStatus(SubmissionStatus.JOINED);
        submissionRepository.save(submission);

        auditLogService.log("CANDIDATE_JOINED", "Joining", updated.getId(), performedBy,
                "Confirmed candidate " + updated.getCandidateName() + " joined on " + updated.getActualJoiningDate());
        notificationService.notifyRole("SUPER_ADMIN", "Candidate Joined - Invoice Eligible",
                "Candidate " + updated.getCandidateName() + " has officially joined. Invoice can now be generated.");

        return updated;
    }

    public Joining markNoShowOrDropOff(Long id, JoiningStatus status, String reason, String performedBy) {
        Joining joining = getJoiningById(id);
        joining.setStatus(status);
        joining.setNotes(reason);
        Joining updated = joiningRepository.save(joining);

        Submission submission = submissionRepository.findById(joining.getSubmissionId())
                .orElseThrow(() -> new IllegalArgumentException("Submission not found"));
        submission.setStatus(SubmissionStatus.REJECTED);
        submission.setRejectionReason(status + ": " + reason);
        submissionRepository.save(submission);

        auditLogService.log("JOINING_" + status, "Joining", updated.getId(), performedBy,
                "Candidate status marked as " + status + ". Reason: " + reason);

        return updated;
    }
}
