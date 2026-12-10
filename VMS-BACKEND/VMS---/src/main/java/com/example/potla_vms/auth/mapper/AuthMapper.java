package com.example.potla_vms.auth.mapper;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

import com.example.potla_vms.auth.dto.LoginHistoryResponse;
import com.example.potla_vms.auth.dto.PermissionResponse;
import com.example.potla_vms.auth.dto.RoleResponse;
import com.example.potla_vms.auth.dto.SessionResponse;
import com.example.potla_vms.auth.dto.UserProfileResponse;
import com.example.potla_vms.auth.dto.UserResponse;
import com.example.potla_vms.auth.entity.LoginHistory;
import com.example.potla_vms.auth.entity.Permission;
import com.example.potla_vms.auth.entity.Role;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserSession;
import com.example.potla_vms.common.util.DeviceInfo;

/** Entity to DTO conversion (entities are never exposed directly by the API). */
public final class AuthMapper {

    private AuthMapper() {
    }

    public static UserResponse toUserResponse(User u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getFullName(), u.getPhone(), u.getRole().getId(),
                u.getRole().getName(), u.getRole().getDisplayName(), u.getStatus().name(), u.isLocked(),
                u.getLockedUntil(), u.isMustChangePassword(), u.getLastLoginAt(), u.getCreatedAt(), u.getUpdatedAt(), u.getClientId(),
                u.isClientAdmin());
    }

    public static UserProfileResponse toProfile(User u, Set<String> permissions) {
        return new UserProfileResponse(u.getId(), u.getEmail(), u.getFullName(), u.getPhone(), u.getRole().getName(),
                u.getRole().getDisplayName(), List.copyOf(permissions), u.isMustChangePassword(), u.getLastLoginAt(),
                u.getClientId(), u.isClientAdmin());
    }

    public static PermissionResponse toPermissionResponse(Permission p) {
        return new PermissionResponse(p.getId(), p.getCode(), p.getDescription(), p.getModule());
    }

    public static RoleResponse toRoleResponse(Role r) {
        List<PermissionResponse> permissions = r.getPermissions().stream()
                .sorted(Comparator.comparing(Permission::getCode))
                .map(AuthMapper::toPermissionResponse)
                .toList();
        return new RoleResponse(r.getId(), r.getName(), r.getDisplayName(), r.getDescription(), r.isSystemRole(),
                permissions);
    }

    public static SessionResponse toSessionResponse(UserSession s, String currentSessionId) {
        return new SessionResponse(s.getSessionId(), s.getDeviceLabel(), s.getIpAddress(), s.getCreatedAt(),
                s.getLastActivityAt(), s.getExpiresAt(), s.getSessionId().equals(currentSessionId));
    }

    public static LoginHistoryResponse toHistoryResponse(LoginHistory h) {
        return new LoginHistoryResponse(h.getId(), h.getUser() != null ? h.getUser().getId() : null,
                h.getEmailAttempted(), h.getEventType().name(), h.isSuccess(), h.getIpAddress(),
                DeviceInfo.describe(h.getUserAgent()), h.getDetails(), h.getCreatedAt());
    }
}
