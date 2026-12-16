package com.vms.allocation;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "allocations")
public class Allocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long requirementId;

    private String requirementTitle;

    @Column(nullable = false)
    private Long vendorId;

    private String vendorName;

    private LocalDate submissionDeadline;

    private Integer submissionCap = 5;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AllocationStatus status = AllocationStatus.OFFERED;

    private String declineReason;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Allocation() {}

    public Allocation(Long requirementId, String requirementTitle, Long vendorId, String vendorName,
                      LocalDate submissionDeadline, Integer submissionCap) {
        this.requirementId = requirementId;
        this.requirementTitle = requirementTitle;
        this.vendorId = vendorId;
        this.vendorName = vendorName;
        this.submissionDeadline = submissionDeadline;
        this.submissionCap = submissionCap;
        this.status = AllocationStatus.OFFERED;
    }

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.status == null) this.status = AllocationStatus.OFFERED;
        if (this.submissionCap == null) this.submissionCap = 5;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRequirementId() {
        return requirementId;
    }

    public void setRequirementId(Long requirementId) {
        this.requirementId = requirementId;
    }

    public String getRequirementTitle() {
        return requirementTitle;
    }

    public void setRequirementTitle(String requirementTitle) {
        this.requirementTitle = requirementTitle;
    }

    public Long getVendorId() {
        return vendorId;
    }

    public void setVendorId(Long vendorId) {
        this.vendorId = vendorId;
    }

    public String getVendorName() {
        return vendorName;
    }

    public void setVendorName(String vendorName) {
        this.vendorName = vendorName;
    }

    public LocalDate getSubmissionDeadline() {
        return submissionDeadline;
    }

    public void setSubmissionDeadline(LocalDate submissionDeadline) {
        this.submissionDeadline = submissionDeadline;
    }

    public Integer getSubmissionCap() {
        return submissionCap;
    }

    public void setSubmissionCap(Integer submissionCap) {
        this.submissionCap = submissionCap;
    }

    public AllocationStatus getStatus() {
        return status;
    }

    public void setStatus(AllocationStatus status) {
        this.status = status;
    }

    public String getDeclineReason() {
        return declineReason;
    }

    public void setDeclineReason(String declineReason) {
        this.declineReason = declineReason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
