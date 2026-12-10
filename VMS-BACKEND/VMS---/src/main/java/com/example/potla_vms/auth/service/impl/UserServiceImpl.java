package com.example.potla_vms.auth.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.auth.dto.UserCreateRequest;
import com.example.potla_vms.auth.dto.UserResponse;
import com.example.potla_vms.auth.dto.UserUpdateRequest;
import com.example.potla_vms.auth.entity.Role;
import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.SecurityEventType;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.auth.mapper.AuthMapper;
import com.example.potla_vms.auth.repository.RoleRepository;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.auth.service.LoginHistoryService;
import com.example.potla_vms.auth.service.SessionService;
import com.example.potla_vms.auth.service.UserService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.common.security.AuthenticatedUser;
import com.example.potla_vms.common.security.SecurityUtils;
import com.example.potla_vms.common.util.ClientInfo;

import jakarta.persistence.criteria.Predicate;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionService sessionService;
    private final LoginHistoryService history;

    public UserServiceImpl(UserRepository userRepository, RoleRepository roleRepository,
                           PasswordEncoder passwordEncoder, SessionService sessionService,
                           LoginHistoryService history) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessionService = sessionService;
        this.history = history;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> search(String query, String roleName, String status, Pageable pageable) {
        final UserStatus statusFilter;
        final boolean lockedFilter;
        if (status == null || status.isBlank()) {
            statusFilter = null;
            lockedFilter = false;
        } else if ("LOCKED".equalsIgnoreCase(status.trim())) {
            statusFilter = null;
            lockedFilter = true;
        } else {
            try {
                statusFilter = UserStatus.valueOf(status.trim().toUpperCase());
                lockedFilter = false;
            } catch (IllegalArgumentException e) {
                throw new BusinessRuleException("INVALID_STATUS_FILTER", "Status must be ACTIVE, INACTIVE or LOCKED.");
            }
        }

        Specification<User> spec = (root, q, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                String like = "%" + query.trim().toLowerCase() + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("fullName")), like),
                        cb.like(cb.lower(root.get("email")), like),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("phone"), "")), like)));
            }
            if (roleName != null && !roleName.isBlank()) {
                p.add(cb.equal(root.get("role").get("name"), roleName.trim()));
            }
            if (statusFilter != null) {
                p.add(cb.equal(root.get("status"), statusFilter));
            }
            if (lockedFilter) {
                p.add(cb.greaterThan(root.<Instant>get("lockedUntil"), Instant.now()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return PageResponse.of(userRepository.findAll(spec, pageable).map(AuthMapper::toUserResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse get(Long id) {
        return AuthMapper.toUserResponse(find(id));
    }

    @Override
    @Transactional
    public UserResponse create(UserCreateRequest request) {
        Role role = roleRepository.findById(request.roleId())
                .orElseThrow(() -> new ResourceNotFoundException("ROLE_NOT_FOUND", "Role not found."));
        if (!RoleNames.INTERNAL.contains(role.getName())) {
            throw new BusinessRuleException("ROLE_NOT_ALLOWED",
                    "Only Super Admin and Admin users are created here. Client and Vendor users are created "
                            + "through client/vendor registration.");
        }
        assertMaySetSuperAdmin(role);

        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("EMAIL_ALREADY_EXISTS", "A user with this email already exists.");
        }

        User user = new User();
        user.setEmail(email);
        user.setFullName(request.fullName().trim());
        user.setPhone(blankToNull(request.phone()));
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setPasswordChangedAt(Instant.now());
        user.setMustChangePassword(true);
        return AuthMapper.toUserResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserResponse update(Long id, UserUpdateRequest request) {
        User user = find(id);
        assertMayManage(user);

        user.setFullName(request.fullName().trim());
        user.setPhone(blankToNull(request.phone()));

        if (request.roleId() != null && !request.roleId().equals(user.getRole().getId())) {
            Role newRole = roleRepository.findById(request.roleId())
                    .orElseThrow(() -> new ResourceNotFoundException("ROLE_NOT_FOUND", "Role not found."));
            if (!RoleNames.INTERNAL.contains(user.getRole().getName()) || !RoleNames.INTERNAL.contains(newRole.getName())) {
                throw new BusinessRuleException("ROLE_CHANGE_NOT_ALLOWED",
                        "Only Super Admin and Admin users can be moved between internal roles.");
            }
            AuthenticatedUser actor = SecurityUtils.requireCurrentUser();
            if (actor.userId().equals(user.getId())) {
                throw new BusinessRuleException("CANNOT_CHANGE_OWN_ROLE", "You cannot change your own role.");
            }
            assertMaySetSuperAdmin(newRole);
            if (RoleNames.SUPER_ADMIN.equals(user.getRole().getName()) && isLastActiveSuperAdmin(user)) {
                throw new BusinessRuleException("LAST_SUPER_ADMIN", "At least one active Super Admin must remain.");
            }
            user.setRole(newRole);
        }
        return AuthMapper.toUserResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserResponse changeStatus(Long id, UserStatus status, ClientInfo client) {
        User user = find(id);
        assertMayManage(user);
        AuthenticatedUser actor = SecurityUtils.requireCurrentUser();

        if (user.getStatus() == status) {
            return AuthMapper.toUserResponse(user);
        }
        if (status == UserStatus.INACTIVE) {
            if (actor.userId().equals(user.getId())) {
                throw new BusinessRuleException("CANNOT_DEACTIVATE_SELF", "You cannot deactivate your own account.");
            }
            if (RoleNames.SUPER_ADMIN.equals(user.getRole().getName()) && isLastActiveSuperAdmin(user)) {
                throw new BusinessRuleException("LAST_SUPER_ADMIN", "At least one active Super Admin must remain.");
            }
        }
        user.setStatus(status);
        userRepository.save(user);
        if (status == UserStatus.INACTIVE) {
            sessionService.revokeAllForUser(user.getId(), "ACCOUNT_DEACTIVATED", null);
        }
        history.record(user, user.getEmail(),
                status == UserStatus.ACTIVE ? SecurityEventType.ACCOUNT_ACTIVATED : SecurityEventType.ACCOUNT_DEACTIVATED,
                true, client, "By " + actor.email());
        return AuthMapper.toUserResponse(user);
    }

    @Override
    @Transactional
    public UserResponse unlock(Long id, ClientInfo client) {
        User user = find(id);
        assertMayManage(user);
        user.setLockedUntil(null);
        user.setFailedLoginAttempts(0);
        userRepository.save(user);
        history.record(user, user.getEmail(), SecurityEventType.ACCOUNT_UNLOCKED, true, client,
                "By " + SecurityUtils.requireCurrentUser().email());
        return AuthMapper.toUserResponse(user);
    }

    @Override
    @Transactional
    public void adminResetPassword(Long id, String newPassword, ClientInfo client) {
        User user = find(id);
        assertMayManage(user);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setPasswordChangedAt(Instant.now());
        user.setMustChangePassword(true);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);
        sessionService.revokeAllForUser(user.getId(), "PASSWORD_RESET_BY_ADMIN", null);
        history.record(user, user.getEmail(), SecurityEventType.PASSWORD_RESET_BY_ADMIN, true, client,
                "By " + SecurityUtils.requireCurrentUser().email());
    }

    // ------------------------------------------------------------------ helpers

    private User find(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found."));
    }

    /** Only a Super Admin may manage another Super Admin (prevents privilege escalation). */
    private void assertMayManage(User target) {
        if (RoleNames.SUPER_ADMIN.equals(target.getRole().getName())
                && !RoleNames.SUPER_ADMIN.equals(SecurityUtils.requireCurrentUser().role())) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "Only a Super Admin can manage a Super Admin account.");
        }
    }

    /** Only a Super Admin may create or promote a Super Admin. */
    private void assertMaySetSuperAdmin(Role role) {
        if (RoleNames.SUPER_ADMIN.equals(role.getName())
                && !RoleNames.SUPER_ADMIN.equals(SecurityUtils.requireCurrentUser().role())) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "Only a Super Admin can assign the Super Admin role.");
        }
    }

    private boolean isLastActiveSuperAdmin(User user) {
        return user.getStatus() == UserStatus.ACTIVE
                && userRepository.countByRole_NameAndStatus(RoleNames.SUPER_ADMIN, UserStatus.ACTIVE) <= 1;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
