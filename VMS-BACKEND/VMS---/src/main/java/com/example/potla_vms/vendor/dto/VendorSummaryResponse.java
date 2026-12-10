package com.example.potla_vms.vendor.dto;

import java.time.Instant;

public record VendorSummaryResponse(Long id, String agencyName, String city, String country, String status, String tier,
                                    String contactName, String contactEmail, Instant submittedAt, Instant reviewedAt) {
}
