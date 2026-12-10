package com.example.potla_vms.client.service.impl;

import java.time.Instant;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.auth.dto.UserResponse;
import com.example.potla_vms.auth.entity.Role;
import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.auth.mapper.AuthMapper;
import com.example.potla_vms.auth.repository.RoleRepository;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.auth.service.SessionService;
import com.example.potla_vms.client.dto.ClientUserCreateRequest;
import com.example.potla_vms.client.dto.ClientUserUpdateRequest;
import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.mapper.ClientMapper;
import com.example.potla_vms.client.repository.ClientRepository;
import com.example.potla_vms.client.service.ClientAccess;
import com.example.potla_vms.client.service.ClientUserService;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;

/** Client user management: the company administrator (or VMS staff) manages the users of one client company. */
@Service
public class ClientUserServiceImpl implements ClientUserService {

    private static final String ENTITY = "CLIENT";

    private final ClientRepository clientRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionService sessionService;
    private final AuditLogService audit;

    public ClientUserServiceImpl(ClientRepository clientRepository, UserRepository userRepository,
                                 RoleRepository roleRepository, PasswordEncoder passwordEncoder,
                                 SessionService sessionService, AuditLogService audit) {
        this.clientRepository = clientRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessionService = sessionService;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> list(ClientAccess access) {
        findClient(access.clientId());
        return userRepository.findByClientIdOrderByFullNameAsc(access.clientId()).stream()
                .map(AuthMapper::toUserResponse).toList();
    }

    @Override
    @Transactional
    public UserResponse create(ClientAccess access, ClientUserCreateRequest request) {
        Client client = findClient(access.clientId());
        access.assertCanModify(client);

        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("EMAIL_ALREADY_EXISTS", "A user with this email already exists.");
        }
        Role role = roleRepository.findByName(RoleNames.CLIENT)
                .orElseThrow(() -> new IllegalStateException("CLIENT role is missing; check Flyway migrations"));

        User user = new User();
        user.setEmail(email);
        user.setFullName(request.fullName().trim());
        user.setPhone(ClientMapper.clean(request.phone()));
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setPasswordChangedAt(Instant.now());
        user.setMustChangePassword(true);
        user.setClientId(client.getId());
        user.setClientAdmin(request.clientAdmin());
        user = userRepository.save(user);

        audit.record(ENTITY, client.getId(), "USER_ADDED", null, null, email);
        return AuthMapper.toUserResponse(user);
    }

    @Override
    @Transactional
    public UserResponse update(ClientAccess access, Long userId, ClientUserUpdateRequest request) {
        Client client = findClient(access.clientId());
        access.assertCanModify(client);
        User user = findUser(client.getId(), userId);

        if (user.isClientAdmin() && !request.clientAdmin()
                && user.getStatus() == UserStatus.ACTIVE && isLastActiveAdmin(client.getId())) {
            throw new BusinessRuleException("LAST_CLIENT_ADMIN", "The company needs at least one active administrator.");
        }
        user.setFullName(request.fullName().trim());
        user.setPhone(ClientMapper.clean(request.phone()));
        user.setClientAdmin(request.clientAdmin());
        return AuthMapper.toUserResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserResponse changeStatus(ClientAccess access, Long userId, UserStatus status) {
        Client client = findClient(access.clientId());
        access.assertCanModify(client);
        User user = findUser(client.getId(), userId);
        if (user.getStatus() == status) {
            return AuthMapper.toUserResponse(user);
        }
        if (status == UserStatus.INACTIVE) {
            if (user.getId().equals(access.userId())) {
                throw new BusinessRuleException("CANNOT_DEACTIVATE_SELF", "You cannot deactivate your own account.");
            }
            if (user.isClientAdmin() && isLastActiveAdmin(client.getId())) {
                throw new BusinessRuleException("LAST_CLIENT_ADMIN", "The company needs at least one active administrator.");
            }
        }
        user.setStatus(status);
        userRepository.save(user);
        if (status == UserStatus.INACTIVE) {
            sessionService.revokeAllForUser(user.getId(), "ACCOUNT_DEACTIVATED", null);
        }
        audit.record(ENTITY, client.getId(), status == UserStatus.ACTIVE ? "USER_ACTIVATED" : "USER_DEACTIVATED", null, null, user.getEmail());
        return AuthMapper.toUserResponse(user);
    }

    @Override
    @Transactional
    public void resetPassword(ClientAccess access, Long userId, String newPassword) {
        Client client = findClient(access.clientId());
        access.assertCanModify(client);
        User user = findUser(client.getId(), userId);
        if (user.getId().equals(access.userId())) {
            throw new BusinessRuleException("USE_CHANGE_PASSWORD", "Use 'Change password' in your profile for your own account.");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setPasswordChangedAt(Instant.now());
        user.setMustChangePassword(true);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);
        sessionService.revokeAllForUser(user.getId(), "PASSWORD_RESET_BY_ADMIN", null);
        audit.record(ENTITY, client.getId(), "USER_PASSWORD_RESET", null, null, user.getEmail());
    }

    private boolean isLastActiveAdmin(Long clientId) {
        return userRepository.countByClientIdAndClientAdminTrueAndStatus(clientId, UserStatus.ACTIVE) <= 1;
    }

    private Client findClient(Long id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CLIENT_NOT_FOUND", "Client not found."));
    }

    private User findUser(Long clientId, Long userId) {
        return userRepository.findByIdAndClientId(userId, clientId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found in this company."));
    }
}
