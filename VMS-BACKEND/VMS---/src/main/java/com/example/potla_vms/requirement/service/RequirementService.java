package com.example.potla_vms.requirement.service;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import com.example.potla_vms.common.document.DocumentResponse;
import com.example.potla_vms.common.document.DocumentService;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.requirement.dto.ApprovalDecisionRequest;
import com.example.potla_vms.requirement.dto.RequirementApprovalResponse;
import com.example.potla_vms.requirement.dto.RequirementDashboardStatsResponse;
import com.example.potla_vms.requirement.dto.RequirementHistoryResponse;
import com.example.potla_vms.requirement.dto.RequirementRequest;
import com.example.potla_vms.requirement.dto.RequirementResponse;
import com.example.potla_vms.requirement.dto.RequirementStatusChangeRequest;
import com.example.potla_vms.requirement.dto.RequirementSummaryResponse;

public interface RequirementService {

    PageResponse<RequirementSummaryResponse> search(String query, String status, Long clientId, String workMode,
                                                    String employmentType, String skill, boolean pendingMyApproval,
                                                    Pageable pageable);

    RequirementDashboardStatsResponse dashboardStats();

    RequirementResponse get(Long id);

    RequirementResponse create(RequirementRequest request);

    RequirementResponse update(Long id, RequirementRequest request);

    RequirementResponse submit(Long id);

    RequirementResponse approve(Long id, ApprovalDecisionRequest request);

    RequirementResponse reject(Long id, ApprovalDecisionRequest request);

    RequirementResponse hold(Long id, RequirementStatusChangeRequest request);

    RequirementResponse reopen(Long id, String reason);

    RequirementResponse close(Long id, RequirementStatusChangeRequest request);

    List<RequirementApprovalResponse> approvals(Long id);

    List<RequirementHistoryResponse> history(Long id);

    List<DocumentResponse> listAttachments(Long id);

    DocumentResponse uploadAttachment(Long id, MultipartFile file, String documentType, String description);

    DocumentService.Download downloadAttachment(Long id, Long documentId);

    void deleteAttachment(Long id, Long documentId);
}
