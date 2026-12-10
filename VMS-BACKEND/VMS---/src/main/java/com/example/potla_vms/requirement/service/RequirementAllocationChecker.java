package com.example.potla_vms.requirement.service;

import java.util.Set;

/**
 * Integration contract for Member 3 (Module 5 - Allocation Management).
 * M5 provides a @Primary or custom bean implementing this interface backed by the `allocations` table.
 */
public interface RequirementAllocationChecker {

    boolean isAllocatedToVendor(Long requirementId, Long vendorUserId);

    Set<Long> allocatedRequirementIdsForVendor(Long vendorUserId);
}
