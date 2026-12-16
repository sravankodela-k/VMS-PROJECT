package com.vms.offer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OfferRepository extends JpaRepository<Offer, Long> {
    List<Offer> findBySubmissionId(Long submissionId);
    List<Offer> findByStatus(OfferStatus status);
}
