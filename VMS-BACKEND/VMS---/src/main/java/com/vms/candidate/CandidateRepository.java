package com.vms.candidate;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CandidateRepository extends JpaRepository<Candidate, Long> {
    List<Candidate> findByVendorId(Long vendorId);
    Optional<Candidate> findByEmail(String email);
    boolean existsByEmail(String email);
}
