package com.example.potla_vms.vendor.dto;

import java.time.Instant;

public record VendorUserResponse(Long id, String email, String fullName, String phone, String status, boolean locked,
                                 boolean mustChangePassword, boolean vendorAdmin, Instant lastLoginAt,
                                 Instant createdAt) {
}
