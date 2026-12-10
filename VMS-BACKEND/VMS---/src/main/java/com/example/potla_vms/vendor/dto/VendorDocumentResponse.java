package com.example.potla_vms.vendor.dto;

import java.time.Instant;

public record VendorDocumentResponse(Long id, String documentType, String fileName, String contentType, long sizeBytes,
                                     String reviewStatus, String reviewRemark, Instant reviewedAt, Instant uploadedAt) {
}
