package com.vms.screening;

import com.vms.audit.AuditLogService;
import com.vms.notification.NotificationService;
import com.vms.submission.Submission;
import com.vms.submission.SubmissionRepository;
import com.vms.submission.SubmissionStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ScreeningService {

    private final ScreeningRepository screeningRepository;
    private final SubmissionRepository submissionRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public ScreeningService(ScreeningRepository screeningRepository,
                            SubmissionRepository submissionRepository,
                            AuditLogService auditLogService,
                            NotificationService notificationService) {
        this.screeningRepository = screeningRepository;
        this.submissionRepository = submissionRepository;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    public List<Screening> getScreeningsBySubmission(Long submissionId) {
        return screeningRepository.findBySubmissionId(submissionId);
    }

    public Screening recordScreening(Screening screening, String performedBy) {
        Submission submission = submissionRepository.findById(screening.getSubmissionId())
                .orElseThrow(() -> new IllegalArgumentException("Submission not found: " + screening.getSubmissionId()));

        screening.setScreenedBy(performedBy);
        Screening saved = screeningRepository.save(screening);

        // Update submission status based on screening decision
        if ("SHORTLISTED".equalsIgnoreCase(screening.getDecision())) {
            submission.setStatus(SubmissionStatus.SHORTLISTED);
            auditLogService.log("CANDIDATE_SHORTLISTED", "Submission", submission.getId(), performedBy,
                    "Screening score: " + screening.getScore() + "/100 - Candidate shortlisted");
            notificationService.notifyRole("CLIENT_ADMIN", "Profile Ready for Client Review",
                    "Candidate " + submission.getCandidateName() + " has been shortlisted for " + submission.getRequirementTitle());
        } else {
            submission.setStatus(SubmissionStatus.REJECTED);
            submission.setRejectionReason("Screening rejected: " + screening.getComments());
            auditLogService.log("CANDIDATE_REJECTED", "Submission", submission.getId(), performedBy,
                    "Screening rejected: " + screening.getComments());
        }
        submissionRepository.save(submission);

        return saved;
    }
}
