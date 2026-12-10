package com.example.potla_vms.auth.service;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.repository.PermissionRepository;

/** Works out the permission codes a user holds. SUPER_ADMIN always holds every permission. */
@Component
public class PermissionResolver {

    private final PermissionRepository permissionRepository;

    public PermissionResolver(PermissionRepository permissionRepository) {
        this.permissionRepository = permissionRepository;
    }

    @Transactional(readOnly = true)
    public Set<String> resolve(User user) {
        List<String> codes = RoleNames.SUPER_ADMIN.equals(user.getRole().getName())
                ? permissionRepository.findAllCodes()
                : permissionRepository.findCodesByRoleId(user.getRole().getId());
        return new TreeSet<>(codes);
    }
}
