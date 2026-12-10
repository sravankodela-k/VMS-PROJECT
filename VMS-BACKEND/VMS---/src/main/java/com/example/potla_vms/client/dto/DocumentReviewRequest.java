package com.example.potla_vms.client.dto;

import com.example.potla_vms.client.entity.ReviewStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DocumentReviewRequest(
        @NotNull(message = "Review decision is required") ReviewStatus status,
        @Size(max = 500, message = "Remark is too long") String remark) {
}
