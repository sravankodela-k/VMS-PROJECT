package com.vms.performance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VendorPerformanceRepository extends JpaRepository<VendorPerformance, Long> {
    List<VendorPerformance> findByVendorId(Long vendorId);
    Optional<VendorPerformance> findFirstByVendorIdOrderByCreatedAtDesc(Long vendorId);
}
