package com.vms.interview;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InterviewRepository extends JpaRepository<Interview, Long> {
    List<Interview> findBySubmissionId(Long submissionId);
    List<Interview> findByStatus(InterviewStatus status);
}
