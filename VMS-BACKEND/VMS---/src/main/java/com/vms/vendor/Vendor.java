package com.vms.vendor;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "vendors")
public class Vendor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String agencyName;

    private String contactPerson;

    @Column(nullable = false)
    private String email;

    private String phone;

    private String panNumber;
    private String gstNumber;
    private String bankAccountNumber;
    private String bankIfsc;

    @Enumerated(EnumType.STRING)
    private VendorTier tier = VendorTier.BRONZE;

    @Column(nullable = false)
    private String status = "PENDING"; // PENDING, APPROVED, REJECTED, BLACKLISTED, SUSPENDED

    private String rejectionReason;

    private Double rating = 4.0;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Vendor() {}

    public Vendor(String agencyName, String contactPerson, String email, String phone, String panNumber, String gstNumber) {
        this.agencyName = agencyName;
        this.contactPerson = contactPerson;
        this.email = email;
        this.phone = phone;
        this.panNumber = panNumber;
        this.gstNumber = gstNumber;
        this.status = "PENDING";
        this.tier = VendorTier.BRONZE;
    }

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.status == null) this.status = "PENDING";
        if (this.tier == null) this.tier = VendorTier.BRONZE;
        if (this.rating == null) this.rating = 4.0;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAgencyName() {
        return agencyName;
    }

    public void setAgencyName(String agencyName) {
        this.agencyName = agencyName;
    }

    public String getContactPerson() {
        return contactPerson;
    }

    public void setContactPerson(String contactPerson) {
        this.contactPerson = contactPerson;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getPanNumber() {
        return panNumber;
    }

    public void setPanNumber(String panNumber) {
        this.panNumber = panNumber;
    }

    public String getGstNumber() {
        return gstNumber;
    }

    public void setGstNumber(String gstNumber) {
        this.gstNumber = gstNumber;
    }

    public String getBankAccountNumber() {
        return bankAccountNumber;
    }

    public void setBankAccountNumber(String bankAccountNumber) {
        this.bankAccountNumber = bankAccountNumber;
    }

    public String getBankIfsc() {
        return bankIfsc;
    }

    public void setBankIfsc(String bankIfsc) {
        this.bankIfsc = bankIfsc;
    }

    public VendorTier getTier() {
        return tier;
    }

    public void setTier(VendorTier tier) {
        this.tier = tier;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public Double getRating() {
        return rating;
    }

    public void setRating(Double rating) {
        this.rating = rating;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
