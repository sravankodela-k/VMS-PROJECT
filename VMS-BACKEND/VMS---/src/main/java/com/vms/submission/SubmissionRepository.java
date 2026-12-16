package com.vms.submission;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    List<Submission> findByRequirementId(Long requirementId);
    List<Submission> findByVendorId(Long vendorId);
    List<Submission> findByCandidateId(Long candidateId);
    boolean existsByCandidateIdAndRequirementId(Long candidateId, Long requirementId);
    long countByRequirementIdAndVendorId(Long requirementId, Long vendorId);
}
