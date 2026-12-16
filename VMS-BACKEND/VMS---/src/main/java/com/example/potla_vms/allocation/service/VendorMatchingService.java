package com.example.potla_vms.allocation.service;

import java.util.List;

import com.example.potla_vms.allocation.dto.VendorSuggestionResponse;
import com.example.potla_vms.requirement.entity.Requirement;
import com.example.potla_vms.vendor.entity.Vendor;

public interface VendorMatchingService {

    /**
     * Staff view (ALLOCATION_CREATE): approved vendors scored against the requirement's skills, location, tier and
     * performance, best first. {@code includeAll=false} keeps only vendors that meet every rule threshold.
     */
    List<VendorSuggestionResponse> suggestForRequirement(Long requirementId, boolean includeAll);

    /** Internal ranking without permission checks (used for automatic reallocation). */
    List<VendorSuggestionResponse> rank(Requirement requirement, boolean includeAll);

    /** Internal: score one vendor against a requirement (recorded on manual allocations). */
    VendorSuggestionResponse scoreVendor(Requirement requirement, Vendor vendor);
}
