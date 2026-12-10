package com.example.potla_vms.vendor.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.potla_vms.vendor.entity.VendorBankDetails;

public interface VendorBankDetailsRepository extends JpaRepository<VendorBankDetails, Long> {

    Optional<VendorBankDetails> findByVendor_Id(Long vendorId);

    boolean existsByVendor_Id(Long vendorId);
}
