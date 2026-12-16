package com.example.potla_vms.allocation.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.potla_vms.allocation.entity.VendorCapability;

public interface VendorCapabilityRepository extends JpaRepository<VendorCapability, Long> {

    List<VendorCapability> findByVendor_IdOrderByCapabilityTypeAscCapabilityValueAsc(Long vendorId);

    List<VendorCapability> findByVendor_IdIn(Collection<Long> vendorIds);

    /** Bulk delete so the delete runs before the re-insert (Hibernate would otherwise insert first and hit the unique key). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from VendorCapability c where c.vendor.id = :vendorId")
    void deleteAllByVendorId(@Param("vendorId") Long vendorId);
}
