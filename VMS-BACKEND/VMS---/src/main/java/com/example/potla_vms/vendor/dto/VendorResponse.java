package com.example.potla_vms.vendor.dto;

import java.time.Instant;
import java.util.List;

public record VendorResponse(Long id, String agencyName, String registrationNumber, String panNumber, String gstNumber,
                             String website, String description, String addressLine1, String addressLine2, String city,
                             String state, String postalCode, String country, String contactName, String contactEmail,
                             String contactPhone, String status, String statusReason, Instant statusChangedAt,
                             String tier, Instant tierChangedAt, Instant submittedAt, Instant reviewedAt,
                             int resubmissionCount, List<String> requiredDocuments, List<String> missingDocuments,
                             boolean canResubmit, boolean vendorAdmin, Instant createdAt) {
}
