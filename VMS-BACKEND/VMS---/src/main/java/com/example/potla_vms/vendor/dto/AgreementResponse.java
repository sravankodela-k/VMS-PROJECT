package com.example.potla_vms.vendor.dto;

import java.time.Instant;
import java.time.LocalDate;

/** status is ACTIVE, TERMINATED, or EXPIRED (an ACTIVE agreement whose expiry date has passed). */
public record AgreementResponse(Long id, String agreementNumber, String title, LocalDate effectiveDate,
                                LocalDate expiryDate, int replacementGuaranteeDays, String notes, String status,
                                String terminationReason, Instant terminatedAt) {
}
