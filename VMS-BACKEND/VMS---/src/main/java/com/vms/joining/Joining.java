package com.vms.joining;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "joinings")
public class Joining {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long offerId;

    @Column(nullable = false)
    private Long submissionId;

    private String candidateName;
    private String clientName;
    private String vendorName;

    private LocalDate expectedJoiningDate;
    private LocalDate actualJoiningDate;

    private String bgvStatus = "PENDING"; // PENDING, VERIFIED, FAILED

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JoiningStatus status = JoiningStatus.EXPECTED;

    private String notes;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Joining() {}

    public Joining(Long offerId, Long submissionId, String candidateName, String clientName, String vendorName,
                   LocalDate expectedJoiningDate) {
        this.offerId = offerId;
        this.submissionId = submissionId;
        this.candidateName = candidateName;
        this.clientName = clientName;
        this.vendorName = vendorName;
        this.expectedJoiningDate = expectedJoiningDate;
        this.status = JoiningStatus.EXPECTED;
        this.bgvStatus = "PENDING";
    }

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.status == null) this.status = JoiningStatus.EXPECTED;
        if (this.bgvStatus == null) this.bgvStatus = "PENDING";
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

    public Long getOfferId() {
        return offerId;
    }

    public void setOfferId(Long offerId) {
        this.offerId = offerId;
    }

    public Long getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(Long submissionId) {
        this.submissionId = submissionId;
    }

    public String getCandidateName() {
        return candidateName;
    }

    public void setCandidateName(String candidateName) {
        this.candidateName = candidateName;
    }

    public String getClientName() {
        return clientName;
    }

    public void setClientName(String clientName) {
        this.clientName = clientName;
    }

    public String getVendorName() {
        return vendorName;
    }

    public void setVendorName(String vendorName) {
        this.vendorName = vendorName;
    }

    public LocalDate getExpectedJoiningDate() {
        return expectedJoiningDate;
    }

    public void setExpectedJoiningDate(LocalDate expectedJoiningDate) {
        this.expectedJoiningDate = expectedJoiningDate;
    }

    public LocalDate getActualJoiningDate() {
        return actualJoiningDate;
    }

    public void setActualJoiningDate(LocalDate actualJoiningDate) {
        this.actualJoiningDate = actualJoiningDate;
    }

    public String getBgvStatus() {
        return bgvStatus;
    }

    public void setBgvStatus(String bgvStatus) {
        this.bgvStatus = bgvStatus;
    }

    public JoiningStatus getStatus() {
        return status;
    }

    public void setStatus(JoiningStatus status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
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
