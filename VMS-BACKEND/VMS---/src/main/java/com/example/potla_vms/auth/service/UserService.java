package com.example.potla_vms.auth.service;

import org.springframework.data.domain.Pageable;

import com.example.potla_vms.auth.dto.UserCreateRequest;
import com.example.potla_vms.auth.dto.UserResponse;
import com.example.potla_vms.auth.dto.UserUpdateRequest;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.common.util.ClientInfo;

public interface UserService {

    /** @param status ACTIVE, INACTIVE or LOCKED (optional) */
    PageResponse<UserResponse> search(String query, String roleName, String status, Pageable pageable);

    UserResponse get(Long id);

    UserResponse create(UserCreateRequest request);

    UserResponse update(Long id, UserUpdateRequest request);

    UserResponse changeStatus(Long id, UserStatus status, ClientInfo client);

    UserResponse unlock(Long id, ClientInfo client);

    void adminResetPassword(Long id, String newPassword, ClientInfo client);
}
