package com.example.potla_vms.allocation.dto;

import java.time.Instant;

public record AllocationRuleResponse(Long id, String ruleName, int skillWeight, int locationWeight, int tierWeight,
                                     int performanceWeight, int minMatchScore, String minTier,
                                     int minPerformanceScore, boolean requireSkillOverlap, int defaultResponseHours,
                                     int defaultSlaHours, int defaultSubmissionCap, int maxVendorsPerRequirement,
                                     String reallocationPolicy, int maxAutoReallocations, Instant updatedAt) {
}
