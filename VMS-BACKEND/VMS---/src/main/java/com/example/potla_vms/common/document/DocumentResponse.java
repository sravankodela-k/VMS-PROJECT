package com.example.potla_vms.common.document;

import java.time.Instant;

public record DocumentResponse(Long id, String entityType, Long entityId, String documentType, String fileName,
                               String contentType, long sizeBytes, String description, Instant uploadedAt,
                               String uploadedByEmail) {

    public static DocumentResponse from(Document doc) {
        return new DocumentResponse(doc.getId(), doc.getEntityType(), doc.getEntityId(), doc.getDocumentType(),
                doc.getFileName(), doc.getContentType(), doc.getSizeBytes(), doc.getDescription(),
                doc.getUploadedAt(), doc.getUploadedByEmail());
    }
}
