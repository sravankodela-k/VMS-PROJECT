package com.example.potla_vms.vendor.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.vendor.entity.VendorUser;

public interface VendorUserRepository extends JpaRepository<VendorUser, Long> {

    Optional<VendorUser> findByUser_Id(Long userId);

    List<VendorUser> findByVendor_IdOrderByUser_FullNameAsc(Long vendorId);

    Optional<VendorUser> findByUser_IdAndVendor_Id(Long userId, Long vendorId);

    List<VendorUser> findByVendor_IdAndVendorAdminTrueAndUser_Status(Long vendorId, UserStatus status);

    long countByVendor_IdAndVendorAdminTrueAndUser_Status(Long vendorId, UserStatus status);
}
