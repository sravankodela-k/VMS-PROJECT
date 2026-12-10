package com.example.potla_vms.vendor.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.potla_vms.vendor.entity.DocumentReviewStatus;
import com.example.potla_vms.vendor.entity.VendorDocument;
import com.example.potla_vms.vendor.entity.VendorDocumentType;

public interface VendorDocumentRepository extends JpaRepository<VendorDocument, Long> {

    List<VendorDocument> findByVendor_IdOrderByUploadedAtDescIdDesc(Long vendorId);

    Optional<VendorDocument> findByIdAndVendor_Id(Long id, Long vendorId);

    long countByVendor_Id(Long vendorId);

    boolean existsByVendor_IdAndDocumentTypeAndReviewStatusNot(Long vendorId, VendorDocumentType type,
                                                               DocumentReviewStatus status);
}
