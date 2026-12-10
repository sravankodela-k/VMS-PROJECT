package com.example.potla_vms.requirement.entity;

import com.example.potla_vms.common.audit.Auditable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Approval sequence configuration (table 20: approval_levels). */
@Entity
@Table(name = "approval_levels")
public class ApprovalLevel extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** NULL = platform default sequence; non-null = override for that client. */
    @Column(name = "client_id")
    private Long clientId;

    @Column(name = "level_order", nullable = false)
    private int levelOrder;

    @Column(name = "level_name", nullable = false, length = 100)
    private String levelName;

    @Enumerated(EnumType.STRING)
    @Column(name = "approver_type", nullable = false, length = 30)
    private ApproverType approverType;

    @Column(name = "approver_user_id")
    private Long approverUserId;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public Long getClientId() { return clientId; }
    public void setClientId(Long clientId) { this.clientId = clientId; }
    public int getLevelOrder() { return levelOrder; }
    public void setLevelOrder(int levelOrder) { this.levelOrder = levelOrder; }
    public String getLevelName() { return levelName; }
    public void setLevelName(String levelName) { this.levelName = levelName; }
    public ApproverType getApproverType() { return approverType; }
    public void setApproverType(ApproverType approverType) { this.approverType = approverType; }
    public Long getApproverUserId() { return approverUserId; }
    public void setApproverUserId(Long approverUserId) { this.approverUserId = approverUserId; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
