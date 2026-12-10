package com.example.potla_vms.auth.dto;

import java.util.List;

public record RoleResponse(Long id, String name, String displayName, String description, boolean systemRole,
                           List<PermissionResponse> permissions) {
}
