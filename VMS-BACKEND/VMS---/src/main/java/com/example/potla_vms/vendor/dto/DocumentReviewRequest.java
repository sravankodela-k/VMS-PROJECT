package com.example.potla_vms.vendor.dto;

import com.example.potla_vms.vendor.entity.DocumentReviewStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DocumentReviewRequest(
        @NotNull(message = "Review decision is required") DocumentReviewStatus status,
        @Size(max = 500, message = "Remark is too long") String remark) {
}
