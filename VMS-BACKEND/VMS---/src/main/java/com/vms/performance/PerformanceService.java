package com.vms.performance;

import com.vms.audit.AuditLogService;
import com.vms.vendor.Vendor;
import com.vms.vendor.VendorRepository;
import com.vms.vendor.VendorTier;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PerformanceService {

    private final VendorPerformanceRepository performanceRepository;
    private final VendorRepository vendorRepository;
    private final AuditLogService auditLogService;

    public PerformanceService(VendorPerformanceRepository performanceRepository,
                              VendorRepository vendorRepository,
                              AuditLogService auditLogService) {
        this.performanceRepository = performanceRepository;
        this.vendorRepository = vendorRepository;
        this.auditLogService = auditLogService;
    }

    public List<VendorPerformance> getAllPerformanceRecords() {
        return performanceRepository.findAll();
    }

    public List<VendorPerformance> getPerformanceByVendor(Long vendorId) {
        return performanceRepository.findByVendorId(vendorId);
    }

    public VendorPerformance savePerformance(VendorPerformance performance, String performedBy) {
        VendorPerformance saved = performanceRepository.save(performance);

        // Sync vendor tier and rating if provided
        vendorRepository.findById(performance.getVendorId()).ifPresent(vendor -> {
            if (performance.getTier() != null) vendor.setTier(performance.getTier());
            if (performance.getRating() != null) vendor.setRating(performance.getRating());
            vendorRepository.save(vendor);
        });

        auditLogService.log("PERFORMANCE_UPDATED", "VendorPerformance", saved.getId(), performedBy,
                "Updated scorecard for vendor: " + saved.getVendorName() + " (" + saved.getTier() + " tier, " + saved.getRating() + " stars)");

        return saved;
    }
}
