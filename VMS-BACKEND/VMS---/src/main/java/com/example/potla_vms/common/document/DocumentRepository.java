package com.example.potla_vms.common.document;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findByEntityTypeAndEntityIdOrderByUploadedAtDescIdDesc(String entityType, Long entityId);

    Optional<Document> findByIdAndEntityTypeAndEntityId(Long id, String entityType, Long entityId);

    long countByEntityTypeAndEntityId(String entityType, Long entityId);
}
