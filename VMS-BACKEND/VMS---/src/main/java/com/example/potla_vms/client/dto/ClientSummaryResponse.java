package com.example.potla_vms.client.dto;

import java.time.Instant;

public record ClientSummaryResponse(Long id, String companyName, String industry, String city, String country,
                                    String status, String contactName, String contactEmail, String contactPhone,
                                    Instant submittedAt, Instant reviewedAt) {
}
