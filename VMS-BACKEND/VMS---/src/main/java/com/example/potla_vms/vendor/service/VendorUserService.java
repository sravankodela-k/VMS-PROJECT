package com.example.potla_vms.vendor.service;

import java.util.List;

import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.vendor.dto.VendorUserCreateRequest;
import com.example.potla_vms.vendor.dto.VendorUserResponse;
import com.example.potla_vms.vendor.dto.VendorUserUpdateRequest;

public interface VendorUserService {

    List<VendorUserResponse> list(VendorAccess access);

    VendorUserResponse create(VendorAccess access, VendorUserCreateRequest request);

    VendorUserResponse update(VendorAccess access, Long userId, VendorUserUpdateRequest request);

    VendorUserResponse changeStatus(VendorAccess access, Long userId, UserStatus status);

    void resetPassword(VendorAccess access, Long userId, String newPassword);
}
