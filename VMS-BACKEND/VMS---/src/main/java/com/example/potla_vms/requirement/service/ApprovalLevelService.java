package com.example.potla_vms.requirement.service;

import java.util.List;

import com.example.potla_vms.requirement.dto.ApprovalLevelResponse;
import com.example.potla_vms.requirement.dto.ApprovalWorkflowRequest;

public interface ApprovalLevelService {

    List<ApprovalLevelResponse> listDefault();

    List<ApprovalLevelResponse> listForClient(Long clientId);

    List<ApprovalLevelResponse> effectiveForClient(Long clientId);

    List<ApprovalLevelResponse> saveWorkflow(ApprovalWorkflowRequest request);

    void resetClientToDefault(Long clientId);
}
