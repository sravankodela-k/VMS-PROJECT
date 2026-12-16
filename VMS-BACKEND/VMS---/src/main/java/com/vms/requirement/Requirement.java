package com.vms.requirement;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "requirements")
public class Requirement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private Long clientId;

    private String clientName;

    private String mandatorySkills; // comma separated e.g. "Java, Spring Boot, Microservices"
    private String optionalSkills;  // e.g. "Docker, Kubernetes, AWS"

    private Double minExperience;
    private Double maxExperience;

    private Double minBudget;
    private Double maxBudget;

    private String location;
    private String workMode; // REMOTE, HYBRID, ONSITE

    private Integer openings = 1;
    private Integer noticePeriodDays = 30;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequirementStatus status = RequirementStatus.DRAFT;

    private String rejectionReason;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Requirement() {}

    public Requirement(String title, String description, Long clientId, String clientName,
                       String mandatorySkills, Double minExperience, Double maxExperience,
                       Double minBudget, Double maxBudget, String location, String workMode, Integer openings) {
        this.title = title;
        this.description = description;
        this.clientId = clientId;
        this.clientName = clientName;
        this.mandatorySkills = mandatorySkills;
        this.minExperience = minExperience;
        this.maxExperience = maxExperience;
        this.minBudget = minBudget;
        this.maxBudget = maxBudget;
        this.location = location;
        this.workMode = workMode;
        this.openings = openings;
        this.status = RequirementStatus.DRAFT;
    }

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.status == null) this.status = RequirementStatus.DRAFT;
        if (this.openings == null) this.openings = 1;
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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public String getClientName() {
        return clientName;
    }

    public void setClientName(String clientName) {
        this.clientName = clientName;
    }

    public String getMandatorySkills() {
        return mandatorySkills;
    }

    public void setMandatorySkills(String mandatorySkills) {
        this.mandatorySkills = mandatorySkills;
    }

    public String getOptionalSkills() {
        return optionalSkills;
    }

    public void setOptionalSkills(String optionalSkills) {
        this.optionalSkills = optionalSkills;
    }

    public Double getMinExperience() {
        return minExperience;
    }

    public void setMinExperience(Double minExperience) {
        this.minExperience = minExperience;
    }

    public Double getMaxExperience() {
        return maxExperience;
    }

    public void setMaxExperience(Double maxExperience) {
        this.maxExperience = maxExperience;
    }

    public Double getMinBudget() {
        return minBudget;
    }

    public void setMinBudget(Double minBudget) {
        this.minBudget = minBudget;
    }

    public Double getMaxBudget() {
        return maxBudget;
    }

    public void setMaxBudget(Double maxBudget) {
        this.maxBudget = maxBudget;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getWorkMode() {
        return workMode;
    }

    public void setWorkMode(String workMode) {
        this.workMode = workMode;
    }

    public Integer getOpenings() {
        return openings;
    }

    public void setOpenings(Integer openings) {
        this.openings = openings;
    }

    public Integer getNoticePeriodDays() {
        return noticePeriodDays;
    }

    public void setNoticePeriodDays(Integer noticePeriodDays) {
        this.noticePeriodDays = noticePeriodDays;
    }

    public RequirementStatus getStatus() {
        return status;
    }

    public void setStatus(RequirementStatus status) {
        this.status = status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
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
