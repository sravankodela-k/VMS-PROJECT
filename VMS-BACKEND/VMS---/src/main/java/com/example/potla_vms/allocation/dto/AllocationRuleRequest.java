package com.example.potla_vms.allocation.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Vendor matching rules: scoring weights, thresholds, allocation defaults and the reallocation policy. */
public record AllocationRuleRequest(
        @NotBlank(message = "Rule name is required") @Size(max = 100, message = "Rule name is too long") String ruleName,
        @NotNull @Min(0) @Max(100) Integer skillWeight,
        @NotNull @Min(0) @Max(100) Integer locationWeight,
        @NotNull @Min(0) @Max(100) Integer tierWeight,
        @NotNull @Min(0) @Max(100) Integer performanceWeight,
        @NotNull @Min(0) @Max(100) Integer minMatchScore,
        String minTier,
        @NotNull @Min(0) @Max(100) Integer minPerformanceScore,
        @NotNull Boolean requireSkillOverlap,
        @NotNull @Min(1) @Max(720) Integer defaultResponseHours,
        @NotNull @Min(1) @Max(2160) Integer defaultSlaHours,
        @NotNull @Min(1) @Max(1000) Integer defaultSubmissionCap,
        @NotNull @Min(1) @Max(20) Integer maxVendorsPerRequirement,
        @NotBlank(message = "Reallocation policy is required") String reallocationPolicy,
        @NotNull @Min(0) @Max(10) Integer maxAutoReallocations) {
}
