package com.example.potla_vms.client.dto;

import java.time.Instant;
import java.util.List;

public record ClientResponse(Long id, String companyName, String registrationNumber, String panNumber,
                             String gstNumber, String industry, String website, String description,
                             String addressLine1, String addressLine2, String city, String state, String postalCode,
                             String country, String status, String statusReason, Instant statusChangedAt,
                             Instant submittedAt, Instant reviewedAt, int resubmissionCount,
                             List<String> requiredDocuments, List<String> missingDocuments, boolean canResubmit,
                             Instant createdAt) {
}
