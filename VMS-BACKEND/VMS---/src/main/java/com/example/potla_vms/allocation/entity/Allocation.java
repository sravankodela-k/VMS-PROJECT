package com.example.potla_vms.allocation.entity;

import com.example.potla_vms.common.audit.Auditable;
import com.example.potla_vms.requirement.entity.Requirement;
import com.example.potla_vms.vendor.entity.Vendor;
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
import java.time.Instant;
import java.time.LocalDate;

/** Vendor allocation of a requirement (table 22: allocations). */
@Entity
@Table(name = "allocations")
public class Allocation extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requirement_id", nullable = false)
    private Requirement requirement;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vendor_id", nullable = false)
    private Vendor vendor;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AllocationStatus status = AllocationStatus.PENDING;

    @Column(name = "submission_deadline", nullable = false)
    private LocalDate submissionDeadline;

    @Column(name = "response_deadline", nullable = false)
    private Instant responseDeadline;

    @Column(name = "sla_hours", nullable = false)
    private int slaHours;

    @Column(name = "sla_due_at")
    private Instant slaDueAt;

    @Column(name = "sla_breached_at")
    private Instant slaBreachedAt;

    @Column(name = "submission_cap", nullable = false)
    private int submissionCap;

    @Column(name = "submissions_count", nullable = false)
    private int submissionsCount;

    @Column(name = "match_score")
    private Integer matchScore;

    @Column(name = "notes", length = 1000)
    private String notes;

    @Column(name = "allocated_by")
    private Long allocatedBy;

    @Column(name = "allocated_at", nullable = false)
    private Instant allocatedAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    @Column(name = "responded_by")
    private Long respondedBy;

    @Column(name = "decline_reason", length = 500)
    private String declineReason;

    @Column(name = "status_reason", length = 500)
    private String statusReason;

    @Column(name = "status_changed_at", nullable = false)
    private Instant statusChangedAt;

    @Column(name = "reallocated_from_id")
    private Long reallocatedFromId;

    @Column(name = "reallocation_depth", nullable = false)
    private int reallocationDepth;

    public Long getId() { return id; }
    public Requirement getRequirement() { return requirement; }
    public void setRequirement(Requirement requirement) { this.requirement = requirement; }
    public Vendor getVendor() { return vendor; }
    public void setVendor(Vendor vendor) { this.vendor = vendor; }
    public AllocationStatus getStatus() { return status; }
    public void setStatus(AllocationStatus status) { this.status = status; }
    public LocalDate getSubmissionDeadline() { return submissionDeadline; }
    public void setSubmissionDeadline(LocalDate submissionDeadline) { this.submissionDeadline = submissionDeadline; }
    public Instant getResponseDeadline() { return responseDeadline; }
    public void setResponseDeadline(Instant responseDeadline) { this.responseDeadline = responseDeadline; }
    public int getSlaHours() { return slaHours; }
    public void setSlaHours(int slaHours) { this.slaHours = slaHours; }
    public Instant getSlaDueAt() { return slaDueAt; }
    public void setSlaDueAt(Instant slaDueAt) { this.slaDueAt = slaDueAt; }
    public Instant getSlaBreachedAt() { return slaBreachedAt; }
    public void setSlaBreachedAt(Instant slaBreachedAt) { this.slaBreachedAt = slaBreachedAt; }
    public int getSubmissionCap() { return submissionCap; }
    public void setSubmissionCap(int submissionCap) { this.submissionCap = submissionCap; }
    public int getSubmissionsCount() { return submissionsCount; }
    public void setSubmissionsCount(int submissionsCount) { this.submissionsCount = submissionsCount; }
    public Integer getMatchScore() { return matchScore; }
    public void setMatchScore(Integer matchScore) { this.matchScore = matchScore; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Long getAllocatedBy() { return allocatedBy; }
    public void setAllocatedBy(Long allocatedBy) { this.allocatedBy = allocatedBy; }
    public Instant getAllocatedAt() { return allocatedAt; }
    public void setAllocatedAt(Instant allocatedAt) { this.allocatedAt = allocatedAt; }
    public Instant getRespondedAt() { return respondedAt; }
    public void setRespondedAt(Instant respondedAt) { this.respondedAt = respondedAt; }
    public Long getRespondedBy() { return respondedBy; }
    public void setRespondedBy(Long respondedBy) { this.respondedBy = respondedBy; }
    public String getDeclineReason() { return declineReason; }
    public void setDeclineReason(String declineReason) { this.declineReason = declineReason; }
    public String getStatusReason() { return statusReason; }
    public void setStatusReason(String statusReason) { this.statusReason = statusReason; }
    public Instant getStatusChangedAt() { return statusChangedAt; }
    public void setStatusChangedAt(Instant statusChangedAt) { this.statusChangedAt = statusChangedAt; }
    public Long getReallocatedFromId() { return reallocatedFromId; }
    public void setReallocatedFromId(Long reallocatedFromId) { this.reallocatedFromId = reallocatedFromId; }
    public int getReallocationDepth() { return reallocationDepth; }
    public void setReallocationDepth(int reallocationDepth) { this.reallocationDepth = reallocationDepth; }
}
