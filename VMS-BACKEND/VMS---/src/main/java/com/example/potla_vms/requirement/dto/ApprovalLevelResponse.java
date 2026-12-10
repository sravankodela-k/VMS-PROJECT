package com.example.potla_vms.requirement.dto;

public record ApprovalLevelResponse(
        Long id,
        Long clientId,
        int levelOrder,
        String levelName,
        String approverType,
        Long approverUserId,
        String approverUserName,
        String approverUserEmail,
        boolean active) {
}
