package com.example.potla_vms.allocation.entity;

import com.example.potla_vms.vendor.entity.Vendor;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

/** A skill or location a vendor is configured to serve; matched against requirements. */
@Entity
@Table(name = "vendor_capabilities")
public class VendorCapability {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vendor_id", nullable = false)
    private Vendor vendor;

    @Enumerated(EnumType.STRING)
    @Column(name = "capability_type", nullable = false, length = 20)
    private CapabilityType capabilityType;

    @Column(name = "capability_value", nullable = false, length = 100)
    private String capabilityValue;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public Long getId() { return id; }
    public Vendor getVendor() { return vendor; }
    public void setVendor(Vendor vendor) { this.vendor = vendor; }
    public CapabilityType getCapabilityType() { return capabilityType; }
    public void setCapabilityType(CapabilityType capabilityType) { this.capabilityType = capabilityType; }
    public String getCapabilityValue() { return capabilityValue; }
    public void setCapabilityValue(String capabilityValue) { this.capabilityValue = capabilityValue; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
