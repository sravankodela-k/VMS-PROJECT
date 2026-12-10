package com.example.potla_vms.requirement.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Requirement approval records (table 19: requirement_approvals). */
@Entity
@Table(name = "requirement_approvals")
public class RequirementApproval {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requirement_id", nullable = false)
    private Requirement requirement;

    @Column(name = "approval_cycle", nullable = false)
    private int approvalCycle = 1;

    @Column(name = "level_order", nullable = false)
    private int levelOrder;

    @Column(name = "level_name", nullable = false, length = 100)
    private String levelName;

    @Enumerated(EnumType.STRING)
    @Column(name = "approver_type", nullable = false, length = 30)
    private ApproverType approverType;

    @Column(name = "assigned_approver_id")
    private Long assignedApproverId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ApprovalStatus status;

    @Column(name = "decided_by")
    private Long decidedBy;

    @Column(name = "decided_by_name", length = 150)
    private String decidedByName;

    @Column(name = "decided_by_email", length = 190)
    private String decidedByEmail;

    @Column(name = "comments", length = 1000)
    private String comments;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Long getId() { return id; }
    public Requirement getRequirement() { return requirement; }
    public void setRequirement(Requirement requirement) { this.requirement = requirement; }
    public int getApprovalCycle() { return approvalCycle; }
    public void setApprovalCycle(int approvalCycle) { this.approvalCycle = approvalCycle; }
    public int getLevelOrder() { return levelOrder; }
    public void setLevelOrder(int levelOrder) { this.levelOrder = levelOrder; }
    public String getLevelName() { return levelName; }
    public void setLevelName(String levelName) { this.levelName = levelName; }
    public ApproverType getApproverType() { return approverType; }
    public void setApproverType(ApproverType approverType) { this.approverType = approverType; }
    public Long getAssignedApproverId() { return assignedApproverId; }
    public void setAssignedApproverId(Long assignedApproverId) { this.assignedApproverId = assignedApproverId; }
    public ApprovalStatus getStatus() { return status; }
    public void setStatus(ApprovalStatus status) { this.status = status; }
    public Long getDecidedBy() { return decidedBy; }
    public void setDecidedBy(Long decidedBy) { this.decidedBy = decidedBy; }
    public String getDecidedByName() { return decidedByName; }
    public void setDecidedByName(String decidedByName) { this.decidedByName = decidedByName; }
    public String getDecidedByEmail() { return decidedByEmail; }
    public void setDecidedByEmail(String decidedByEmail) { this.decidedByEmail = decidedByEmail; }
    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
    public Instant getDecidedAt() { return decidedAt; }
    public void setDecidedAt(Instant decidedAt) { this.decidedAt = decidedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
