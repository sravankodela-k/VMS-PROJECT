package com.example.potla_vms.requirement.dto;

import com.example.potla_vms.requirement.entity.ApproverType;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ApprovalLevelItemRequest(
        @NotNull(message = "Level order is required") @Min(value = 1, message = "Level order must be >= 1") Integer levelOrder,
        @NotBlank(message = "Level name is required") @Size(max = 100) String levelName,
        @NotNull(message = "Approver type is required") ApproverType approverType,
        Long approverUserId) {
}
