package com.example.potla_vms.client.dto;

import java.time.Instant;

public record ClientDocumentResponse(Long id, String documentType, String fileName, String contentType,
                                     long sizeBytes, String reviewStatus, String reviewRemark, Instant reviewedAt,
                                     Instant uploadedAt) {
}
