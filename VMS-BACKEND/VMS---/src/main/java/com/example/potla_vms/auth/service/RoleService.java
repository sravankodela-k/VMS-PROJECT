package com.example.potla_vms.auth.service;

import java.util.List;
import java.util.Set;

import com.example.potla_vms.auth.dto.RoleCreateRequest;
import com.example.potla_vms.auth.dto.RoleResponse;
import com.example.potla_vms.auth.dto.RoleUpdateRequest;

public interface RoleService {

    List<RoleResponse> list();

    RoleResponse get(Long id);

    RoleResponse create(RoleCreateRequest request);

    RoleResponse update(Long id, RoleUpdateRequest request);

    void delete(Long id);

    RoleResponse assignPermissions(Long id, Set<Long> permissionIds);
}
