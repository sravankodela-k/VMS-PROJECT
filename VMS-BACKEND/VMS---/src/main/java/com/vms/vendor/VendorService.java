package com.vms.vendor;

import com.vms.audit.AuditLogService;
import com.vms.notification.NotificationService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class VendorService {

    private final VendorRepository vendorRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public VendorService(VendorRepository vendorRepository,
                         AuditLogService auditLogService,
                         NotificationService notificationService) {
        this.vendorRepository = vendorRepository;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    public List<Vendor> getAllVendors() {
        return vendorRepository.findAll();
    }

    public Vendor getVendorById(Long id) {
        return vendorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Vendor not found with id: " + id));
    }

    public Vendor createVendor(Vendor vendor, String performedBy) {
        vendor.setStatus("PENDING");
        Vendor saved = vendorRepository.save(vendor);
        auditLogService.log("VENDOR_REGISTERED", "Vendor", saved.getId(), performedBy, "Registered vendor agency: " + saved.getAgencyName());
        notificationService.notifyRole("SUPER_ADMIN", "New Vendor Registration", "Agency " + saved.getAgencyName() + " submitted registration.");
        return saved;
    }

    public Vendor updateStatus(Long id, String status, String reason, String performedBy) {
        Vendor vendor = getVendorById(id);
        vendor.setStatus(status);
        if ("REJECTED".equalsIgnoreCase(status) || "BLACKLISTED".equalsIgnoreCase(status) || "SUSPENDED".equalsIgnoreCase(status)) {
            vendor.setRejectionReason(reason);
        }
        Vendor updated = vendorRepository.save(vendor);
        auditLogService.log("VENDOR_STATUS_UPDATED", "Vendor", updated.getId(), performedBy, "Status changed to " + status + (reason != null ? " Reason: " + reason : ""));
        notificationService.notifyRole("VENDOR_ADMIN", "Vendor Status Updated", "Agency " + vendor.getAgencyName() + " status is now " + status);
        return updated;
    }

    public Vendor updateTier(Long id, VendorTier tier, String performedBy) {
        Vendor vendor = getVendorById(id);
        vendor.setTier(tier);
        Vendor updated = vendorRepository.save(vendor);
        auditLogService.log("VENDOR_TIER_UPDATED", "Vendor", updated.getId(), performedBy, "Tier changed to " + tier);
        return updated;
    }
}
