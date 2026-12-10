package com.example.potla_vms.requirement.dto;

import jakarta.validation.constraints.Size;

public record ApprovalDecisionRequest(@Size(max = 1000, message = "Comments must be at most 1000 characters") String comments) {
}
