package com.example.potla_vms.requirement.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.potla_vms.requirement.entity.ApprovalStatus;
import com.example.potla_vms.requirement.entity.RequirementApproval;

public interface RequirementApprovalRepository extends JpaRepository<RequirementApproval, Long> {

    List<RequirementApproval> findByRequirement_IdOrderByApprovalCycleDescLevelOrderAsc(Long requirementId);

    List<RequirementApproval> findByRequirement_IdAndApprovalCycleOrderByLevelOrderAsc(Long requirementId, int approvalCycle);

    Optional<RequirementApproval> findByRequirement_IdAndApprovalCycleAndLevelOrder(Long requirementId, int approvalCycle,
                                                                                    int levelOrder);

    List<RequirementApproval> findByRequirement_IdAndApprovalCycleAndStatus(Long requirementId, int approvalCycle,
                                                                            ApprovalStatus status);
}
