package com.example.potla_vms.vendor.service.impl;

import java.time.Instant;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.auth.entity.Role;
import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.auth.repository.RoleRepository;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.auth.service.SessionService;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.vendor.dto.VendorUserCreateRequest;
import com.example.potla_vms.vendor.dto.VendorUserResponse;
import com.example.potla_vms.vendor.dto.VendorUserUpdateRequest;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorUser;
import com.example.potla_vms.vendor.mapper.VendorMapper;
import com.example.potla_vms.vendor.repository.VendorRepository;
import com.example.potla_vms.vendor.repository.VendorUserRepository;
import com.example.potla_vms.vendor.service.VendorAccess;
import com.example.potla_vms.vendor.service.VendorUserService;

/** Vendor user management: the agency administrator (or VMS staff) manages the users of one agency. */
@Service
public class VendorUserServiceImpl implements VendorUserService {

    private static final String ENTITY = "VENDOR";

    private final VendorRepository vendorRepository;
    private final VendorUserRepository vendorUserRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionService sessionService;
    private final AuditLogService audit;

    public VendorUserServiceImpl(VendorRepository vendorRepository, VendorUserRepository vendorUserRepository,
                                 UserRepository userRepository, RoleRepository roleRepository,
                                 PasswordEncoder passwordEncoder, SessionService sessionService, AuditLogService audit) {
        this.vendorRepository = vendorRepository;
        this.vendorUserRepository = vendorUserRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessionService = sessionService;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public List<VendorUserResponse> list(VendorAccess access) {
        findVendor(access.vendorId());
        return vendorUserRepository.findByVendor_IdOrderByUser_FullNameAsc(access.vendorId()).stream()
                .map(VendorMapper::toUser).toList();
    }

    @Override
    @Transactional
    public VendorUserResponse create(VendorAccess access, VendorUserCreateRequest request) {
        Vendor vendor = findVendor(access.vendorId());
        access.assertCanModify(vendor);
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("EMAIL_ALREADY_EXISTS", "A user with this email already exists.");
        }
        Role role = roleRepository.findByName(RoleNames.VENDOR)
                .orElseThrow(() -> new IllegalStateException("VENDOR role is missing; check Flyway migrations"));

        Instant now = Instant.now();
        User user = new User();
        user.setEmail(email);
        user.setFullName(request.fullName().trim());
        user.setPhone(VendorMapper.clean(request.phone()));
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setPasswordChangedAt(now);
        user.setMustChangePassword(true);
        user = userRepository.save(user);

        VendorUser mapping = new VendorUser();
        mapping.setVendor(vendor);
        mapping.setUser(user);
        mapping.setVendorAdmin(request.vendorAdmin());
        mapping.setCreatedAt(now);
        mapping = vendorUserRepository.save(mapping);

        audit.record(ENTITY, vendor.getId(), "USER_ADDED", null, null, email);
        return VendorMapper.toUser(mapping);
    }

    @Override
    @Transactional
    public VendorUserResponse update(VendorAccess access, Long userId, VendorUserUpdateRequest request) {
        Vendor vendor = findVendor(access.vendorId());
        access.assertCanModify(vendor);
        VendorUser mapping = findMapping(vendor.getId(), userId);
        User user = mapping.getUser();

        if (mapping.isVendorAdmin() && !request.vendorAdmin()
                && user.getStatus() == UserStatus.ACTIVE && isLastActiveAdmin(vendor.getId())) {
            throw new BusinessRuleException("LAST_VENDOR_ADMIN", "The agency needs at least one active administrator.");
        }
        user.setFullName(request.fullName().trim());
        user.setPhone(VendorMapper.clean(request.phone()));
        userRepository.save(user);
        mapping.setVendorAdmin(request.vendorAdmin());
        return VendorMapper.toUser(vendorUserRepository.save(mapping));
    }

    @Override
    @Transactional
    public VendorUserResponse changeStatus(VendorAccess access, Long userId, UserStatus status) {
        Vendor vendor = findVendor(access.vendorId());
        access.assertCanModify(vendor);
        VendorUser mapping = findMapping(vendor.getId(), userId);
        User user = mapping.getUser();
        if (user.getStatus() == status) {
            return VendorMapper.toUser(mapping);
        }
        if (status == UserStatus.INACTIVE) {
            if (user.getId().equals(access.userId())) {
                throw new BusinessRuleException("CANNOT_DEACTIVATE_SELF", "You cannot deactivate your own account.");
            }
            if (mapping.isVendorAdmin() && isLastActiveAdmin(vendor.getId())) {
                throw new BusinessRuleException("LAST_VENDOR_ADMIN", "The agency needs at least one active administrator.");
            }
        }
        user.setStatus(status);
        userRepository.save(user);
        if (status == UserStatus.INACTIVE) {
            sessionService.revokeAllForUser(user.getId(), "ACCOUNT_DEACTIVATED", null);
        }
        audit.record(ENTITY, vendor.getId(), status == UserStatus.ACTIVE ? "USER_ACTIVATED" : "USER_DEACTIVATED", null, null, user.getEmail());
        return VendorMapper.toUser(mapping);
    }

    @Override
    @Transactional
    public void resetPassword(VendorAccess access, Long userId, String newPassword) {
        Vendor vendor = findVendor(access.vendorId());
        access.assertCanModify(vendor);
        VendorUser mapping = findMapping(vendor.getId(), userId);
        User user = mapping.getUser();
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
        audit.record(ENTITY, vendor.getId(), "USER_PASSWORD_RESET", null, null, user.getEmail());
    }

    private boolean isLastActiveAdmin(Long vendorId) {
        return vendorUserRepository.countByVendor_IdAndVendorAdminTrueAndUser_Status(vendorId, UserStatus.ACTIVE) <= 1;
    }

    private Vendor findVendor(Long id) {
        return vendorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("VENDOR_NOT_FOUND", "Vendor not found."));
    }

    private VendorUser findMapping(Long vendorId, Long userId) {
        return vendorUserRepository.findByUser_IdAndVendor_Id(userId, vendorId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found in this agency."));
    }
}
