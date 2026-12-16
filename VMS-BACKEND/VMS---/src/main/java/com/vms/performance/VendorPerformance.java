package com.vms.performance;

import com.vms.vendor.VendorTier;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "vendor_performance")
public class VendorPerformance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long vendorId;

    private String vendorName;

    private String period; // e.g. "2026-Q4"

    private Integer totalSubmissions = 0;
    private Integer totalShortlisted = 0;
    private Integer totalInterviews = 0;
    private Integer totalJoined = 0;

    private Double submissionToInterviewRatio = 0.0;
    private Double interviewToOfferRatio = 0.0;
    private Double offerToJoinRatio = 0.0;
    private Double averageResponseDays = 2.0;

    private Double rating = 4.5;

    @Enumerated(EnumType.STRING)
    private VendorTier tier = VendorTier.GOLD;

    private LocalDateTime createdAt;

    public VendorPerformance() {}

    public VendorPerformance(Long vendorId, String vendorName, String period, Integer totalSubmissions,
                             Integer totalShortlisted, Integer totalInterviews, Integer totalJoined,
                             Double rating, VendorTier tier) {
        this.vendorId = vendorId;
        this.vendorName = vendorName;
        this.period = period;
        this.totalSubmissions = totalSubmissions;
        this.totalShortlisted = totalShortlisted;
        this.totalInterviews = totalInterviews;
        this.totalJoined = totalJoined;
        this.submissionToInterviewRatio = totalSubmissions > 0 ? (totalInterviews * 100.0 / totalSubmissions) : 0.0;
        this.interviewToOfferRatio = totalInterviews > 0 ? (totalJoined * 100.0 / totalInterviews) : 0.0;
        this.offerToJoinRatio = totalJoined > 0 ? 100.0 : 0.0;
        this.rating = rating;
        this.tier = tier;
        this.createdAt = LocalDateTime.now();
    }

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getPeriod() {
        return period;
    }

    public void setPeriod(String period) {
        this.period = period;
    }

    public Integer getTotalSubmissions() {
        return totalSubmissions;
    }

    public void setTotalSubmissions(Integer totalSubmissions) {
        this.totalSubmissions = totalSubmissions;
    }

    public Integer getTotalShortlisted() {
        return totalShortlisted;
    }

    public void setTotalShortlisted(Integer totalShortlisted) {
        this.totalShortlisted = totalShortlisted;
    }

    public Integer getTotalInterviews() {
        return totalInterviews;
    }

    public void setTotalInterviews(Integer totalInterviews) {
        this.totalInterviews = totalInterviews;
    }

    public Integer getTotalJoined() {
        return totalJoined;
    }

    public void setTotalJoined(Integer totalJoined) {
        this.totalJoined = totalJoined;
    }

    public Double getSubmissionToInterviewRatio() {
        return submissionToInterviewRatio;
    }

    public void setSubmissionToInterviewRatio(Double submissionToInterviewRatio) {
        this.submissionToInterviewRatio = submissionToInterviewRatio;
    }

    public Double getInterviewToOfferRatio() {
        return interviewToOfferRatio;
    }

    public void setInterviewToOfferRatio(Double interviewToOfferRatio) {
        this.interviewToOfferRatio = interviewToOfferRatio;
    }

    public Double getOfferToJoinRatio() {
        return offerToJoinRatio;
    }

    public void setOfferToJoinRatio(Double offerToJoinRatio) {
        this.offerToJoinRatio = offerToJoinRatio;
    }

    public Double getAverageResponseDays() {
        return averageResponseDays;
    }

    public void setAverageResponseDays(Double averageResponseDays) {
        this.averageResponseDays = averageResponseDays;
    }

    public Double getRating() {
        return rating;
    }

    public void setRating(Double rating) {
        this.rating = rating;
    }

    public VendorTier getTier() {
        return tier;
    }

    public void setTier(VendorTier tier) {
        this.tier = tier;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
