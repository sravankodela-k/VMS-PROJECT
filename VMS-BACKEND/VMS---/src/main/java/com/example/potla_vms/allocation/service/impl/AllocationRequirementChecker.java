package com.example.potla_vms.allocation.service.impl;

import java.util.HashSet;
import java.util.Set;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.allocation.entity.AllocationStatus;
import com.example.potla_vms.allocation.repository.AllocationRepository;
import com.example.potla_vms.requirement.service.RequirementAllocationChecker;
import com.example.potla_vms.vendor.entity.VendorStatus;
import com.example.potla_vms.vendor.repository.VendorUserRepository;

/**
 * Module 5's implementation of the Module 4 hook: a vendor user may view a requirement while their agency (approved)
 * holds a pending or accepted allocation of it. Declined, expired and revoked allocations no longer grant access.
 * Replaces the "nothing allocated" fallback in RequirementConfig.
 */
@Component
@Primary
public class AllocationRequirementChecker implements RequirementAllocationChecker {

    private static final Set<AllocationStatus> VISIBLE = Set.of(AllocationStatus.PENDING, AllocationStatus.ACCEPTED);

    private final AllocationRepository allocationRepository;
    private final VendorUserRepository vendorUserRepository;

    public AllocationRequirementChecker(AllocationRepository allocationRepository,
                                        VendorUserRepository vendorUserRepository) {
        this.allocationRepository = allocationRepository;
        this.vendorUserRepository = vendorUserRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isAllocatedToVendor(Long requirementId, Long vendorUserId) {
        return vendorUserRepository.findByUser_Id(vendorUserId)
                .map(vu -> allocationRepository.existsVisibleToVendor(requirementId, vu.getVendor().getId(), VISIBLE,
                        VendorStatus.APPROVED))
                .orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Long> allocatedRequirementIdsForVendor(Long vendorUserId) {
        Set<Long> ids = new HashSet<>();
        vendorUserRepository.findByUser_Id(vendorUserId).ifPresent(vu -> ids.addAll(
                allocationRepository.findVisibleRequirementIds(vu.getVendor().getId(), VISIBLE, VendorStatus.APPROVED)));
        return ids;
    }
}
