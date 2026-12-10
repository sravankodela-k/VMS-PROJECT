package com.example.potla_vms.auth.service.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.auth.dto.RoleCreateRequest;
import com.example.potla_vms.auth.dto.RoleResponse;
import com.example.potla_vms.auth.dto.RoleUpdateRequest;
import com.example.potla_vms.auth.entity.Permission;
import com.example.potla_vms.auth.entity.Role;
import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.mapper.AuthMapper;
import com.example.potla_vms.auth.repository.PermissionRepository;
import com.example.potla_vms.auth.repository.RoleRepository;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.auth.service.RoleService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;

@Service
public class RoleServiceImpl implements RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRepository userRepository;

    public RoleServiceImpl(RoleRepository roleRepository, PermissionRepository permissionRepository,
                           UserRepository userRepository) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleResponse> list() {
        return roleRepository.findAllWithPermissions().stream().map(AuthMapper::toRoleResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RoleResponse get(Long id) {
        return AuthMapper.toRoleResponse(find(id));
    }

    @Override
    @Transactional
    public RoleResponse create(RoleCreateRequest request) {
        String name = request.name().trim().toUpperCase();
        if (roleRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("ROLE_ALREADY_EXISTS", "A role with this name already exists.");
        }
        Role role = new Role();
        role.setName(name);
        role.setDisplayName(request.displayName().trim());
        role.setDescription(blankToNull(request.description()));
        role.setSystemRole(false);
        return AuthMapper.toRoleResponse(roleRepository.save(role));
    }

    @Override
    @Transactional
    public RoleResponse update(Long id, RoleUpdateRequest request) {
        Role role = find(id);
        role.setDisplayName(request.displayName().trim());
        role.setDescription(blankToNull(request.description()));
        return AuthMapper.toRoleResponse(roleRepository.save(role));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Role role = find(id);
        if (role.isSystemRole()) {
            throw new BusinessRuleException("SYSTEM_ROLE_PROTECTED", "System roles cannot be deleted.");
        }
        if (userRepository.countByRole_Id(id) > 0) {
            throw new BusinessRuleException("ROLE_IN_USE", "This role is assigned to users and cannot be deleted.");
        }
        roleRepository.delete(role);
    }

    @Override
    @Transactional
    public RoleResponse assignPermissions(Long id, Set<Long> permissionIds) {
        Role role = find(id);
        if (RoleNames.SUPER_ADMIN.equals(role.getName())) {
            throw new BusinessRuleException("SUPER_ADMIN_PERMISSIONS_LOCKED",
                    "Super Admin always holds every permission and cannot be changed.");
        }
        Set<Long> ids = new HashSet<>(permissionIds);
        List<Permission> found = permissionRepository.findAllById(ids);
        if (found.size() != ids.size()) {
            throw new ResourceNotFoundException("PERMISSION_NOT_FOUND", "One or more permissions do not exist.");
        }
        role.getPermissions().clear();
        role.getPermissions().addAll(found);
        return AuthMapper.toRoleResponse(roleRepository.save(role));
    }

    private Role find(Long id) {
        return roleRepository.findWithPermissionsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ROLE_NOT_FOUND", "Role not found."));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
