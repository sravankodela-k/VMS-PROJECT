package com.example.potla_vms.allocation.service;

import java.util.List;

import com.example.potla_vms.allocation.dto.AllocationRuleRequest;
import com.example.potla_vms.allocation.dto.AllocationRuleResponse;
import com.example.potla_vms.allocation.dto.VendorCapabilityRequest;
import com.example.potla_vms.allocation.dto.VendorCapabilityResponse;
import com.example.potla_vms.allocation.entity.AllocationRule;

public interface AllocationRuleService {

    /** Active rule set for the screens (ALLOCATION_VIEW or ALLOCATION_RULE_MANAGE). */
    AllocationRuleResponse getRule();

    /** ALLOCATION_RULE_MANAGE. */
    AllocationRuleResponse updateRule(AllocationRuleRequest request);

    /** Internal: the active rule entity, or the built-in defaults when none is stored. No permission check. */
    AllocationRule currentRule();

    /** Approved vendors with the skills / locations they are configured for (ALLOCATION_VIEW or ALLOCATION_RULE_MANAGE). */
    List<VendorCapabilityResponse> listVendorCapabilities();

    VendorCapabilityResponse getCapabilities(Long vendorId);

    /** ALLOCATION_RULE_MANAGE: replaces the vendor's skills and locations. */
    VendorCapabilityResponse updateCapabilities(Long vendorId, VendorCapabilityRequest request);
}
