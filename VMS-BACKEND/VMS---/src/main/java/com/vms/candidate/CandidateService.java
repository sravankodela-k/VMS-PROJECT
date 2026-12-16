package com.vms.candidate;

import com.vms.audit.AuditLogService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CandidateService {

    private final CandidateRepository candidateRepository;
    private final AuditLogService auditLogService;

    public CandidateService(CandidateRepository candidateRepository, AuditLogService auditLogService) {
        this.candidateRepository = candidateRepository;
        this.auditLogService = auditLogService;
    }

    public List<Candidate> getAllCandidates() {
        return candidateRepository.findAll();
    }

    public List<Candidate> getCandidatesByVendor(Long vendorId) {
        return candidateRepository.findByVendorId(vendorId);
    }

    public Candidate getCandidateById(Long id) {
        return candidateRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Candidate not found with id: " + id));
    }

    public Candidate createCandidate(Candidate candidate, String performedBy) {
        if (!candidate.isConsentGiven()) {
            throw new IllegalArgumentException("Candidate consent is mandatory before creation (Rule 8)");
        }
        if (candidateRepository.existsByEmail(candidate.getEmail())) {
            throw new IllegalArgumentException("Candidate with email " + candidate.getEmail() + " already exists in system");
        }

        Candidate saved = candidateRepository.save(candidate);
        auditLogService.log("CANDIDATE_CREATED", "Candidate", saved.getId(), performedBy,
                "Candidate created: " + saved.getFullName() + " (" + saved.getEmail() + ")");

        return saved;
    }
}
