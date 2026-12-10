package com.example.potla_vms.vendor.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.potla_vms.vendor.entity.VendorAgreement;

public interface VendorAgreementRepository extends JpaRepository<VendorAgreement, Long> {

    List<VendorAgreement> findByVendor_IdOrderByEffectiveDateDescIdDesc(Long vendorId);

    Optional<VendorAgreement> findByIdAndVendor_Id(Long id, Long vendorId);

    boolean existsByAgreementNumberIgnoreCase(String agreementNumber);

    boolean existsByAgreementNumberIgnoreCaseAndIdNot(String agreementNumber, Long id);
}
