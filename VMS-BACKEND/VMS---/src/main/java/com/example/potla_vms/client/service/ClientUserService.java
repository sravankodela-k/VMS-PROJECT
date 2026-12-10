package com.example.potla_vms.client.service;

import java.util.List;

import com.example.potla_vms.auth.dto.UserResponse;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.client.dto.ClientUserCreateRequest;
import com.example.potla_vms.client.dto.ClientUserUpdateRequest;

public interface ClientUserService {

    List<UserResponse> list(ClientAccess access);

    UserResponse create(ClientAccess access, ClientUserCreateRequest request);

    UserResponse update(ClientAccess access, Long userId, ClientUserUpdateRequest request);

    UserResponse changeStatus(ClientAccess access, Long userId, UserStatus status);

    void resetPassword(ClientAccess access, Long userId, String newPassword);
}
