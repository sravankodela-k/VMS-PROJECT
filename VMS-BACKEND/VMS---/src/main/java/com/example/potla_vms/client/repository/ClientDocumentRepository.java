package com.example.potla_vms.client.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.potla_vms.client.entity.ClientDocument;
import com.example.potla_vms.client.entity.DocumentType;
import com.example.potla_vms.client.entity.ReviewStatus;

public interface ClientDocumentRepository extends JpaRepository<ClientDocument, Long> {

    List<ClientDocument> findByClient_IdOrderByUploadedAtDescIdDesc(Long clientId);

    Optional<ClientDocument> findByIdAndClient_Id(Long id, Long clientId);

    long countByClient_Id(Long clientId);

    boolean existsByClient_IdAndDocumentTypeAndReviewStatusNot(Long clientId, DocumentType type, ReviewStatus status);
}
