package com.vms.interview;

import com.vms.audit.AuditLogService;
import com.vms.notification.NotificationService;
import com.vms.submission.Submission;
import com.vms.submission.SubmissionRepository;
import com.vms.submission.SubmissionStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class InterviewService {

    private final InterviewRepository interviewRepository;
    private final SubmissionRepository submissionRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public InterviewService(InterviewRepository interviewRepository,
                            SubmissionRepository submissionRepository,
                            AuditLogService auditLogService,
                            NotificationService notificationService) {
        this.interviewRepository = interviewRepository;
        this.submissionRepository = submissionRepository;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    public List<Interview> getAllInterviews() {
        return interviewRepository.findAll();
    }

    public List<Interview> getInterviewsBySubmission(Long submissionId) {
        return interviewRepository.findBySubmissionId(submissionId);
    }

    public Interview scheduleInterview(Interview interview, String performedBy) {
        Submission submission = submissionRepository.findById(interview.getSubmissionId())
                .orElseThrow(() -> new IllegalArgumentException("Submission not found: " + interview.getSubmissionId()));

        interview.setCandidateName(submission.getCandidateName());
        interview.setStatus(InterviewStatus.SCHEDULED);
        Interview saved = interviewRepository.save(interview);

        // Update submission status
        submission.setStatus(SubmissionStatus.INTERVIEW_SCHEDULED);
        submissionRepository.save(submission);

        auditLogService.log("INTERVIEW_SCHEDULED", "Interview", saved.getId(), performedBy,
                "Scheduled " + saved.getRoundName() + " for candidate: " + saved.getCandidateName() + " with " + saved.getInterviewerName());
        notificationService.notifyRole("CLIENT_ADMIN", "Interview Scheduled",
                "Interview scheduled with " + saved.getCandidateName() + " on " + saved.getInterviewDate());

        return saved;
    }

    public Interview submitFeedback(Long id, String feedback, Integer rating, InterviewStatus status, String performedBy) {
        Interview interview = interviewRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Interview not found: " + id));

        interview.setFeedback(feedback);
        interview.setRating(rating);
        interview.setStatus(status);
        Interview updated = interviewRepository.save(interview);

        Submission submission = submissionRepository.findById(interview.getSubmissionId())
                .orElseThrow(() -> new IllegalArgumentException("Submission not found"));

        if (status == InterviewStatus.PASSED) {
            submission.setStatus(SubmissionStatus.INTERVIEW_PASSED);
            auditLogService.log("INTERVIEW_PASSED", "Interview", updated.getId(), performedBy,
                    "Passed round: " + updated.getRoundName() + " Rating: " + rating + "/5");
            notificationService.notifyRole("CLIENT_ADMIN", "Interview Passed",
                    "Candidate " + submission.getCandidateName() + " passed " + updated.getRoundName() + ". Ready for selection/next round.");
        } else if (status == InterviewStatus.FAILED) {
            submission.setStatus(SubmissionStatus.REJECTED);
            submission.setRejectionReason("Interview failed: " + feedback);
            auditLogService.log("INTERVIEW_FAILED", "Interview", updated.getId(), performedBy,
                    "Failed round: " + updated.getRoundName() + ". Feedback: " + feedback);
        }
        submissionRepository.save(submission);

        return updated;
    }
}
