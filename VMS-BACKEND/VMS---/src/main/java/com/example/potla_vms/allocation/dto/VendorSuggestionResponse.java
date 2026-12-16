package com.example.potla_vms.allocation.dto;

import java.util.List;

/**
 * One vendor scored against a requirement. {@code eligible} is false when the vendor misses a rule threshold; staff can
 * still allocate such a vendor manually (every approved vendor can be picked), the reasons explain what is missing.
 */
public record VendorSuggestionResponse(Long vendorId, String agencyName, String tier, String city, String state,
                                       int matchScore, int skillScore, int locationScore, int tierScore,
                                       int performanceScore, List<String> matchedSkills,
                                       List<String> missingMandatorySkills, String locationMatch, boolean eligible,
                                       List<String> ineligibleReasons, long activeAllocations,
                                       String existingAllocationStatus) {
}
