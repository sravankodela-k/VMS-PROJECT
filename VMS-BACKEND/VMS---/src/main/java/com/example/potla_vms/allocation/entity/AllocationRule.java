package com.example.potla_vms.allocation.entity;

import com.example.potla_vms.common.audit.Auditable;
import com.example.potla_vms.vendor.entity.VendorTier;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Vendor matching rules (table 23: allocation_rules): weights, thresholds, defaults and reallocation policy. */
@Entity
@Table(name = "allocation_rules")
public class AllocationRule extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rule_name", nullable = false, length = 100)
    private String ruleName;

    @Column(name = "skill_weight", nullable = false)
    private int skillWeight = 50;

    @Column(name = "location_weight", nullable = false)
    private int locationWeight = 20;

    @Column(name = "tier_weight", nullable = false)
    private int tierWeight = 15;

    @Column(name = "performance_weight", nullable = false)
    private int performanceWeight = 15;

    @Column(name = "min_match_score", nullable = false)
    private int minMatchScore = 50;

    @Enumerated(EnumType.STRING)
    @Column(name = "min_tier", length = 10)
    private VendorTier minTier;

    @Column(name = "min_performance_score", nullable = false)
    private int minPerformanceScore;

    @Column(name = "require_skill_overlap", nullable = false)
    private boolean requireSkillOverlap = true;

    @Column(name = "default_response_hours", nullable = false)
    private int defaultResponseHours = 48;

    @Column(name = "default_sla_hours", nullable = false)
    private int defaultSlaHours = 72;

    @Column(name = "default_submission_cap", nullable = false)
    private int defaultSubmissionCap = 10;

    @Column(name = "max_vendors_per_requirement", nullable = false)
    private int maxVendorsPerRequirement = 5;

    @Enumerated(EnumType.STRING)
    @Column(name = "reallocation_policy", nullable = false, length = 10)
    private ReallocationPolicy reallocationPolicy = ReallocationPolicy.MANUAL;

    @Column(name = "max_auto_reallocations", nullable = false)
    private int maxAutoReallocations = 2;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }
    public int getSkillWeight() { return skillWeight; }
    public void setSkillWeight(int skillWeight) { this.skillWeight = skillWeight; }
    public int getLocationWeight() { return locationWeight; }
    public void setLocationWeight(int locationWeight) { this.locationWeight = locationWeight; }
    public int getTierWeight() { return tierWeight; }
    public void setTierWeight(int tierWeight) { this.tierWeight = tierWeight; }
    public int getPerformanceWeight() { return performanceWeight; }
    public void setPerformanceWeight(int performanceWeight) { this.performanceWeight = performanceWeight; }
    public int getMinMatchScore() { return minMatchScore; }
    public void setMinMatchScore(int minMatchScore) { this.minMatchScore = minMatchScore; }
    public VendorTier getMinTier() { return minTier; }
    public void setMinTier(VendorTier minTier) { this.minTier = minTier; }
    public int getMinPerformanceScore() { return minPerformanceScore; }
    public void setMinPerformanceScore(int minPerformanceScore) { this.minPerformanceScore = minPerformanceScore; }
    public boolean isRequireSkillOverlap() { return requireSkillOverlap; }
    public void setRequireSkillOverlap(boolean requireSkillOverlap) { this.requireSkillOverlap = requireSkillOverlap; }
    public int getDefaultResponseHours() { return defaultResponseHours; }
    public void setDefaultResponseHours(int defaultResponseHours) { this.defaultResponseHours = defaultResponseHours; }
    public int getDefaultSlaHours() { return defaultSlaHours; }
    public void setDefaultSlaHours(int defaultSlaHours) { this.defaultSlaHours = defaultSlaHours; }
    public int getDefaultSubmissionCap() { return defaultSubmissionCap; }
    public void setDefaultSubmissionCap(int defaultSubmissionCap) { this.defaultSubmissionCap = defaultSubmissionCap; }
    public int getMaxVendorsPerRequirement() { return maxVendorsPerRequirement; }
    public void setMaxVendorsPerRequirement(int maxVendorsPerRequirement) { this.maxVendorsPerRequirement = maxVendorsPerRequirement; }
    public ReallocationPolicy getReallocationPolicy() { return reallocationPolicy; }
    public void setReallocationPolicy(ReallocationPolicy reallocationPolicy) { this.reallocationPolicy = reallocationPolicy; }
    public int getMaxAutoReallocations() { return maxAutoReallocations; }
    public void setMaxAutoReallocations(int maxAutoReallocations) { this.maxAutoReallocations = maxAutoReallocations; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
