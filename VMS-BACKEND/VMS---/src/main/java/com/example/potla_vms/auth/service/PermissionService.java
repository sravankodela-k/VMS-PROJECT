package com.example.potla_vms.auth.service;

import java.util.List;

import org.springframework.data.domain.Pageable;

import com.example.potla_vms.auth.dto.PermissionCreateRequest;
import com.example.potla_vms.auth.dto.PermissionResponse;
import com.example.potla_vms.auth.dto.PermissionUpdateRequest;
import com.example.potla_vms.common.response.PageResponse;

public interface PermissionService {

    PageResponse<PermissionResponse> search(String query, Pageable pageable);

    List<PermissionResponse> listAll();

    PermissionResponse create(PermissionCreateRequest request);

    PermissionResponse update(Long id, PermissionUpdateRequest request);

    void delete(Long id);
}
