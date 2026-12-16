package com.vms.allocation;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AllocationRepository extends JpaRepository<Allocation, Long> {
    List<Allocation> findByRequirementId(Long requirementId);
    List<Allocation> findByVendorId(Long vendorId);
    List<Allocation> findByVendorIdAndStatus(Long vendorId, AllocationStatus status);
}
