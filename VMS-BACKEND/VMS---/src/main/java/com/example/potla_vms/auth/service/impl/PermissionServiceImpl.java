package com.example.potla_vms.auth.service.impl;

import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.auth.dto.PermissionCreateRequest;
import com.example.potla_vms.auth.dto.PermissionResponse;
import com.example.potla_vms.auth.dto.PermissionUpdateRequest;
import com.example.potla_vms.auth.entity.Permission;
import com.example.potla_vms.auth.mapper.AuthMapper;
import com.example.potla_vms.auth.repository.PermissionRepository;
import com.example.potla_vms.auth.service.PermissionService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.response.PageResponse;

@Service
public class PermissionServiceImpl implements PermissionService {

    /** Permissions referenced by @PreAuthorize in this module; deleting them would lock administrators out. */
    static final Set<String> PROTECTED_CODES = Set.of(
            "USER_VIEW", "USER_CREATE", "USER_UPDATE", "USER_STATUS", "USER_UNLOCK", "USER_RESET_PASSWORD",
            "ROLE_VIEW", "ROLE_MANAGE", "PERMISSION_VIEW", "PERMISSION_MANAGE", "ROLE_PERMISSION_ASSIGN",
            "SESSION_VIEW_ALL", "SESSION_REVOKE_ANY", "SECURITY_EVENT_VIEW_ALL",
            "CLIENT_VIEW", "CLIENT_UPDATE", "CLIENT_REVIEW", "CLIENT_STATUS", "CLIENT_USER_MANAGE",
            "VENDOR_VIEW", "VENDOR_UPDATE", "VENDOR_REVIEW", "VENDOR_STATUS", "VENDOR_USER_MANAGE",
            "VENDOR_AGREEMENT_MANAGE", "VENDOR_BANK_REVEAL");

    private final PermissionRepository repository;

    public PermissionServiceImpl(PermissionRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PermissionResponse> search(String query, Pageable pageable) {
        String pattern = "%" + (query == null ? "" : query.trim().toLowerCase()) + "%";
        return PageResponse.of(repository.search(pattern, pageable).map(AuthMapper::toPermissionResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PermissionResponse> listAll() {
        return repository.findAll(Sort.by("module", "code")).stream().map(AuthMapper::toPermissionResponse).toList();
    }

    @Override
    @Transactional
    public PermissionResponse create(PermissionCreateRequest request) {
        String code = request.code().trim().toUpperCase();
        if (repository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("PERMISSION_ALREADY_EXISTS", "A permission with this code already exists.");
        }
        Permission p = new Permission();
        p.setCode(code);
        p.setDescription(blankToNull(request.description()));
        p.setModule(request.module().trim().toUpperCase());
        return AuthMapper.toPermissionResponse(repository.save(p));
    }

    @Override
    @Transactional
    public PermissionResponse update(Long id, PermissionUpdateRequest request) {
        Permission p = find(id);
        p.setDescription(blankToNull(request.description()));
        p.setModule(request.module().trim().toUpperCase());
        return AuthMapper.toPermissionResponse(repository.save(p));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Permission p = find(id);
        if (PROTECTED_CODES.contains(p.getCode())) {
            throw new BusinessRuleException("SYSTEM_PERMISSION_PROTECTED",
                    "This permission is used by the application and cannot be deleted.");
        }
        repository.removeFromAllRoles(id);
        repository.delete(p);
    }

    private Permission find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PERMISSION_NOT_FOUND", "Permission not found."));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
