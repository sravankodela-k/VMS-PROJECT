package com.example.potla_vms.requirement.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

public record ApprovalWorkflowRequest(
        Long clientId,
        @NotEmpty(message = "At least one approval level is required") @Valid List<ApprovalLevelItemRequest> levels) {
}
