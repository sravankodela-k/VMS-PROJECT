package com.example.potla_vms.vendor.service;

import java.util.List;

import org.springframework.data.domain.Pageable;

import com.example.potla_vms.common.audit.AuditLogResponse;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.vendor.dto.VendorDirectoryResponse;
import com.example.potla_vms.vendor.dto.VendorProfileRequest;
import com.example.potla_vms.vendor.dto.VendorResponse;
import com.example.potla_vms.vendor.dto.VendorSummaryResponse;
import com.example.potla_vms.vendor.entity.VendorTier;

public interface VendorService {

    PageResponse<VendorSummaryResponse> search(String query, String status, String tier, Pageable pageable);

    /** Approved vendors only, limited fields: the "Client: view approved" capability. */
    PageResponse<VendorDirectoryResponse> approvedDirectory(String query, Pageable pageable);

    VendorResponse get(VendorAccess access);

    VendorResponse updateProfile(VendorAccess access, VendorProfileRequest request);

    VendorResponse approve(Long vendorId, VendorTier tier);

    VendorResponse reject(Long vendorId, String reason);

    VendorResponse suspend(Long vendorId, String reason);

    VendorResponse activate(Long vendorId);

    VendorResponse blacklist(Long vendorId, String reason);

    /** Lifts a blacklist: the vendor becomes SUSPENDED and must be reactivated explicitly. */
    VendorResponse liftBlacklist(Long vendorId, String reason);

    VendorResponse changeTier(Long vendorId, VendorTier tier, String reason);

    VendorResponse resubmit(VendorAccess access);

    List<AuditLogResponse> statusHistory(VendorAccess access);

    /** Rule 4: only approved and active vendors may receive new allocations (used by the allocation module). */
    boolean isApprovedAndActive(Long vendorId);
}
