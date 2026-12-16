package com.vms.offer;

import com.vms.audit.AuditLogService;
import com.vms.notification.NotificationService;
import com.vms.submission.Submission;
import com.vms.submission.SubmissionRepository;
import com.vms.submission.SubmissionStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OfferService {

    private final OfferRepository offerRepository;
    private final SubmissionRepository submissionRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public OfferService(OfferRepository offerRepository,
                        SubmissionRepository submissionRepository,
                        AuditLogService auditLogService,
                        NotificationService notificationService) {
        this.offerRepository = offerRepository;
        this.submissionRepository = submissionRepository;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    public List<Offer> getAllOffers() {
        return offerRepository.findAll();
    }

    public Offer getOfferById(Long id) {
        return offerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Offer not found: " + id));
    }

    public Offer createOffer(Offer offer, String performedBy) {
        Submission submission = submissionRepository.findById(offer.getSubmissionId())
                .orElseThrow(() -> new IllegalArgumentException("Submission not found: " + offer.getSubmissionId()));

        offer.setCandidateName(submission.getCandidateName());
        offer.setStatus(OfferStatus.PENDING_APPROVAL);
        Offer saved = offerRepository.save(offer);

        submission.setStatus(SubmissionStatus.SELECTED);
        submissionRepository.save(submission);

        auditLogService.log("OFFER_CREATED", "Offer", saved.getId(), performedBy,
                "Created offer for " + saved.getCandidateName() + " with CTC: " + saved.getCtc());
        notificationService.notifyRole("CLIENT_ADMIN", "Offer Approval Required",
                "New offer generated for " + saved.getCandidateName() + " awaiting approval.");

        return saved;
    }

    public Offer updateStatus(Long id, OfferStatus status, String performedBy) {
        Offer offer = getOfferById(id);
        offer.setStatus(status);
        Offer updated = offerRepository.save(offer);

        Submission submission = submissionRepository.findById(offer.getSubmissionId())
                .orElseThrow(() -> new IllegalArgumentException("Submission not found"));

        if (status == OfferStatus.APPROVED) {
            submission.setStatus(SubmissionStatus.OFFERED);
            auditLogService.log("OFFER_APPROVED", "Offer", updated.getId(), performedBy,
                    "Offer approved and released to " + offer.getCandidateName());
            notificationService.notifyRole("VENDOR_ADMIN", "Offer Released",
                    "Offer released to candidate " + offer.getCandidateName());
        } else if (status == OfferStatus.ACCEPTED) {
            submission.setStatus(SubmissionStatus.OFFER_ACCEPTED);
            auditLogService.log("OFFER_ACCEPTED", "Offer", updated.getId(), performedBy,
                    "Candidate accepted offer! Ready for joining & onboarding.");
            notificationService.notifyRole("INTERNAL_RECRUITER", "Offer Accepted",
                    "Candidate " + offer.getCandidateName() + " accepted offer. Proceed to joining.");
        }
        submissionRepository.save(submission);

        return updated;
    }
}
