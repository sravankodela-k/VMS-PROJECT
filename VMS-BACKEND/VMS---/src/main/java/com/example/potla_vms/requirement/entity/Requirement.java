package com.example.potla_vms.requirement.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.common.audit.Auditable;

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

/** Hiring requirement (table 17: requirements). */
@Entity
@Table(name = "requirements")
public class Requirement extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "requirement_code", nullable = false, unique = true, length = 30)
    private String requirementCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "department", length = 100)
    private String department;

    @Column(name = "job_description", nullable = false, columnDefinition = "TEXT")
    private String jobDescription;

    @Column(name = "responsibilities", columnDefinition = "TEXT")
    private String responsibilities;

    @Column(name = "education_requirement", length = 150)
    private String educationRequirement;

    @Column(name = "certifications", length = 300)
    private String certifications;

    @Column(name = "min_experience_years", nullable = false, precision = 4, scale = 1)
    private BigDecimal minExperienceYears;

    @Column(name = "max_experience_years", nullable = false, precision = 4, scale = 1)
    private BigDecimal maxExperienceYears;

    @Column(name = "location", nullable = false, length = 150)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(name = "work_mode", nullable = false, length = 30)
    private WorkMode workMode;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", nullable = false, length = 30)
    private EmploymentType employmentType;

    @Column(name = "min_ctc", nullable = false, precision = 14, scale = 2)
    private BigDecimal minCtc;

    @Column(name = "max_ctc", nullable = false, precision = 14, scale = 2)
    private BigDecimal maxCtc;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "INR";

    @Column(name = "openings", nullable = false)
    private int openings;

    @Column(name = "filled_openings", nullable = false)
    private int filledOpenings;

    @Column(name = "notice_period_days", nullable = false)
    private int noticePeriodDays = 30;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private RequirementPriority priority = RequirementPriority.MEDIUM;

    @Column(name = "target_date")
    private LocalDate targetDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private RequirementStatus status = RequirementStatus.DRAFT;

    @Column(name = "status_reason", length = 500)
    private String statusReason;

    @Column(name = "current_approval_level")
    private Integer currentApprovalLevel;

    @Column(name = "total_approval_levels")
    private Integer totalApprovalLevels;

    @Column(name = "approval_cycle", nullable = false)
    private int approvalCycle;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "submitted_by")
    private Long submittedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "approved_by")
    private Long approvedBy;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "closed_by")
    private Long closedBy;

    public Long getId() { return id; }
    public String getRequirementCode() { return requirementCode; }
    public void setRequirementCode(String requirementCode) { this.requirementCode = requirementCode; }
    public Client getClient() { return client; }
    public void setClient(Client client) { this.client = client; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getJobDescription() { return jobDescription; }
    public void setJobDescription(String jobDescription) { this.jobDescription = jobDescription; }
    public String getResponsibilities() { return responsibilities; }
    public void setResponsibilities(String responsibilities) { this.responsibilities = responsibilities; }
    public String getEducationRequirement() { return educationRequirement; }
    public void setEducationRequirement(String educationRequirement) { this.educationRequirement = educationRequirement; }
    public String getCertifications() { return certifications; }
    public void setCertifications(String certifications) { this.certifications = certifications; }
    public BigDecimal getMinExperienceYears() { return minExperienceYears; }
    public void setMinExperienceYears(BigDecimal minExperienceYears) { this.minExperienceYears = minExperienceYears; }
    public BigDecimal getMaxExperienceYears() { return maxExperienceYears; }
    public void setMaxExperienceYears(BigDecimal maxExperienceYears) { this.maxExperienceYears = maxExperienceYears; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public WorkMode getWorkMode() { return workMode; }
    public void setWorkMode(WorkMode workMode) { this.workMode = workMode; }
    public EmploymentType getEmploymentType() { return employmentType; }
    public void setEmploymentType(EmploymentType employmentType) { this.employmentType = employmentType; }
    public BigDecimal getMinCtc() { return minCtc; }
    public void setMinCtc(BigDecimal minCtc) { this.minCtc = minCtc; }
    public BigDecimal getMaxCtc() { return maxCtc; }
    public void setMaxCtc(BigDecimal maxCtc) { this.maxCtc = maxCtc; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public int getOpenings() { return openings; }
    public void setOpenings(int openings) { this.openings = openings; }
    public int getFilledOpenings() { return filledOpenings; }
    public void setFilledOpenings(int filledOpenings) { this.filledOpenings = filledOpenings; }
    public int getNoticePeriodDays() { return noticePeriodDays; }
    public void setNoticePeriodDays(int noticePeriodDays) { this.noticePeriodDays = noticePeriodDays; }
    public RequirementPriority getPriority() { return priority; }
    public void setPriority(RequirementPriority priority) { this.priority = priority; }
    public LocalDate getTargetDate() { return targetDate; }
    public void setTargetDate(LocalDate targetDate) { this.targetDate = targetDate; }
    public RequirementStatus getStatus() { return status; }
    public void setStatus(RequirementStatus status) { this.status = status; }
    public String getStatusReason() { return statusReason; }
    public void setStatusReason(String statusReason) { this.statusReason = statusReason; }
    public Integer getCurrentApprovalLevel() { return currentApprovalLevel; }
    public void setCurrentApprovalLevel(Integer currentApprovalLevel) { this.currentApprovalLevel = currentApprovalLevel; }
    public Integer getTotalApprovalLevels() { return totalApprovalLevels; }
    public void setTotalApprovalLevels(Integer totalApprovalLevels) { this.totalApprovalLevels = totalApprovalLevels; }
    public int getApprovalCycle() { return approvalCycle; }
    public void setApprovalCycle(int approvalCycle) { this.approvalCycle = approvalCycle; }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
    public Long getSubmittedBy() { return submittedBy; }
    public void setSubmittedBy(Long submittedBy) { this.submittedBy = submittedBy; }
    public Instant getApprovedAt() { return approvedAt; }
    public void setApprovedAt(Instant approvedAt) { this.approvedAt = approvedAt; }
    public Long getApprovedBy() { return approvedBy; }
    public void setApprovedBy(Long approvedBy) { this.approvedBy = approvedBy; }
    public Instant getClosedAt() { return closedAt; }
    public void setClosedAt(Instant closedAt) { this.closedAt = closedAt; }
    public Long getClosedBy() { return closedBy; }
    public void setClosedBy(Long closedBy) { this.closedBy = closedBy; }
}
