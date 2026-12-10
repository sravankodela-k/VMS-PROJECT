package com.example.potla_vms.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.potla_vms.auth.dto.RoleCreateRequest;
import com.example.potla_vms.auth.dto.UserCreateRequest;
import com.example.potla_vms.auth.dto.UserUpdateRequest;
import com.example.potla_vms.auth.entity.Permission;
import com.example.potla_vms.auth.entity.Role;
import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.auth.repository.PermissionRepository;
import com.example.potla_vms.auth.repository.RoleRepository;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.auth.service.LoginHistoryService;
import com.example.potla_vms.auth.service.SessionService;
import com.example.potla_vms.auth.service.impl.PermissionServiceImpl;
import com.example.potla_vms.auth.service.impl.RoleServiceImpl;
import com.example.potla_vms.auth.service.impl.UserServiceImpl;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.security.AuthenticatedUser;
import com.example.potla_vms.common.util.ClientInfo;
import com.example.potla_vms.support.TestFixtures;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserAndRoleServiceTest {

    private static final ClientInfo CLIENT = new ClientInfo("127.0.0.1", "JUnit");

    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;
    @Mock PermissionRepository permissionRepository;
    @Mock SessionService sessionService;
    @Mock LoginHistoryService history;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private UserServiceImpl users;
    private RoleServiceImpl roles;
    private Role superRole;
    private Role adminRole;
    private Role clientRole;

    @BeforeEach
    void setUp() {
        users = new UserServiceImpl(userRepository, roleRepository, encoder, sessionService, history);
        roles = new RoleServiceImpl(roleRepository, permissionRepository, userRepository);
        superRole = TestFixtures.role(1, RoleNames.SUPER_ADMIN, true);
        adminRole = TestFixtures.role(2, RoleNames.ADMIN, true);
        clientRole = TestFixtures.role(4, RoleNames.CLIENT, true);
        when(roleRepository.findById(1L)).thenReturn(Optional.of(superRole));
        when(roleRepository.findById(2L)).thenReturn(Optional.of(adminRole));
        when(roleRepository.findById(4L)).thenReturn(Optional.of(clientRole));
        when(userRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(roleRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        loginAs(1L, RoleNames.SUPER_ADMIN);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(long id, String role) {
        AuthenticatedUser principal = new AuthenticatedUser(id, "actor@vms.test", "Actor", role, "s");
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    }

    private UserCreateRequest createRequest(long roleId, String email) {
        return new UserCreateRequest(email, "New Person", "", roleId, "Str0ng!Pass");
    }

    // ---------------------------------------------------------------- users

    @Test
    void createsInternalUserWithHashedPasswordAndForcedPasswordChange() {
        var res = users.create(createRequest(2, " New.Admin@VMS.test "));
        assertEquals("new.admin@vms.test", res.email());
        assertTrue(res.mustChangePassword());
        assertEquals("ACTIVE", res.status());
    }

    @Test
    void passwordIsStoredHashedNotInClearText() {
        users.create(createRequest(2, "hash@vms.test"));
        org.mockito.ArgumentCaptor<User> captor = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertTrue(captor.getValue().getPasswordHash().startsWith("$2"));
        assertTrue(encoder.matches("Str0ng!Pass", captor.getValue().getPasswordHash()));
    }

    @Test
    void duplicateEmailIsRejectedWithConflict() {
        when(userRepository.existsByEmailIgnoreCase("dup@vms.test")).thenReturn(true);
        DuplicateResourceException ex = assertThrows(DuplicateResourceException.class,
                () -> users.create(createRequest(2, "dup@vms.test")));
        assertEquals("EMAIL_ALREADY_EXISTS", ex.getErrorCode());
    }

    @Test
    void clientAndVendorUsersCannotBeCreatedHere() {
        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> users.create(createRequest(4, "c@vms.test")));
        assertEquals("ROLE_NOT_ALLOWED", ex.getErrorCode());
    }

    @Test
    void onlySuperAdminCanCreateAnotherSuperAdmin() {
        loginAs(2L, RoleNames.ADMIN);
        assertThrows(ForbiddenOperationException.class, () -> users.create(createRequest(1, "boss@vms.test")));
    }

    @Test
    void adminCannotManageASuperAdminAccount() {
        User boss = TestFixtures.user(9, "boss@vms.test", superRole, "x");
        when(userRepository.findById(9L)).thenReturn(Optional.of(boss));
        loginAs(2L, RoleNames.ADMIN);
        assertThrows(ForbiddenOperationException.class, () -> users.changeStatus(9L, UserStatus.INACTIVE, CLIENT));
        assertThrows(ForbiddenOperationException.class, () -> users.adminResetPassword(9L, "Str0ng!Pass", CLIENT));
        assertThrows(ForbiddenOperationException.class, () -> users.unlock(9L, CLIENT));
    }

    @Test
    void cannotDeactivateYourselfOrTheLastSuperAdmin() {
        User me = TestFixtures.user(1, "me@vms.test", superRole, "x");
        when(userRepository.findById(1L)).thenReturn(Optional.of(me));
        assertEquals("CANNOT_DEACTIVATE_SELF", assertThrows(BusinessRuleException.class,
                () -> users.changeStatus(1L, UserStatus.INACTIVE, CLIENT)).getErrorCode());

        User other = TestFixtures.user(8, "other@vms.test", superRole, "x");
        when(userRepository.findById(8L)).thenReturn(Optional.of(other));
        when(userRepository.countByRole_NameAndStatus(RoleNames.SUPER_ADMIN, UserStatus.ACTIVE)).thenReturn(1L);
        assertEquals("LAST_SUPER_ADMIN", assertThrows(BusinessRuleException.class,
                () -> users.changeStatus(8L, UserStatus.INACTIVE, CLIENT)).getErrorCode());
    }

    @Test
    void deactivatingAUserSignsOutAllTheirDevices() {
        User admin = TestFixtures.user(3, "a@vms.test", adminRole, "x");
        when(userRepository.findById(3L)).thenReturn(Optional.of(admin));
        users.changeStatus(3L, UserStatus.INACTIVE, CLIENT);
        assertEquals(UserStatus.INACTIVE, admin.getStatus());
        verify(sessionService).revokeAllForUser(3L, "ACCOUNT_DEACTIVATED", null);
    }

    @Test
    void unlockClearsLockAndFailedAttempts() {
        User admin = TestFixtures.user(3, "a@vms.test", adminRole, "x");
        admin.setLockedUntil(java.time.Instant.now().plusSeconds(600));
        admin.setFailedLoginAttempts(4);
        when(userRepository.findById(3L)).thenReturn(Optional.of(admin));
        var res = users.unlock(3L, CLIENT);
        assertEquals(false, res.locked());
        assertEquals(0, admin.getFailedLoginAttempts());
    }

    @Test
    void adminResetPasswordForcesChangeAndSignsOutDevices() {
        User admin = TestFixtures.user(3, "a@vms.test", adminRole, "old");
        when(userRepository.findById(3L)).thenReturn(Optional.of(admin));
        users.adminResetPassword(3L, "T3mp!Passw0rd", CLIENT);
        assertTrue(encoder.matches("T3mp!Passw0rd", admin.getPasswordHash()));
        assertTrue(admin.isMustChangePassword());
        verify(sessionService).revokeAllForUser(3L, "PASSWORD_RESET_BY_ADMIN", null);
    }

    @Test
    void roleChangeIsRestrictedToInternalRolesAndNotSelf() {
        User client = TestFixtures.user(7, "c@vms.test", clientRole, "x");
        when(userRepository.findById(7L)).thenReturn(Optional.of(client));
        assertEquals("ROLE_CHANGE_NOT_ALLOWED", assertThrows(BusinessRuleException.class,
                () -> users.update(7L, new UserUpdateRequest("C", null, 2L))).getErrorCode());

        User me = TestFixtures.user(1, "me@vms.test", superRole, "x");
        when(userRepository.findById(1L)).thenReturn(Optional.of(me));
        assertEquals("CANNOT_CHANGE_OWN_ROLE", assertThrows(BusinessRuleException.class,
                () -> users.update(1L, new UserUpdateRequest("Me", null, 2L))).getErrorCode());
    }

    @Test
    void unknownUserGives404() {
        when(userRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> users.get(404L));
    }

    // ---------------------------------------------------------------- roles

    @Test
    void createRoleIsUppercasedCustomAndRejectsDuplicates() {
        var created = roles.create(new RoleCreateRequest("HR_REVIEWER", "HR Reviewer", "desc"));
        assertEquals("HR_REVIEWER", created.name());
        assertEquals(false, created.systemRole());

        when(roleRepository.existsByNameIgnoreCase("ADMIN")).thenReturn(true);
        assertThrows(DuplicateResourceException.class, () -> roles.create(new RoleCreateRequest("ADMIN", "Admin", null)));
    }

    @Test
    void systemRolesAndRolesInUseCannotBeDeleted() {
        when(roleRepository.findWithPermissionsById(2L)).thenReturn(Optional.of(adminRole));
        assertEquals("SYSTEM_ROLE_PROTECTED", assertThrows(BusinessRuleException.class, () -> roles.delete(2L)).getErrorCode());

        Role custom = TestFixtures.role(20, "CUSTOM_ROLE", false);
        when(roleRepository.findWithPermissionsById(20L)).thenReturn(Optional.of(custom));
        when(userRepository.countByRole_Id(20L)).thenReturn(3L);
        assertEquals("ROLE_IN_USE", assertThrows(BusinessRuleException.class, () -> roles.delete(20L)).getErrorCode());

        when(userRepository.countByRole_Id(20L)).thenReturn(0L);
        roles.delete(20L);
        verify(roleRepository).delete(custom);
    }

    @Test
    void superAdminPermissionsAreLocked() {
        when(roleRepository.findWithPermissionsById(1L)).thenReturn(Optional.of(superRole));
        assertEquals("SUPER_ADMIN_PERMISSIONS_LOCKED", assertThrows(BusinessRuleException.class,
                () -> roles.assignPermissions(1L, Set.of(1L))).getErrorCode());
    }

    @Test
    void assignPermissionsReplacesTheMappingAndValidatesIds() {
        when(roleRepository.findWithPermissionsById(2L)).thenReturn(Optional.of(adminRole));
        Permission p1 = new Permission();
        ReflectionTestUtils.setField(p1, "id", 11L);
        p1.setCode("USER_VIEW");
        Permission p2 = new Permission();
        ReflectionTestUtils.setField(p2, "id", 12L);
        p2.setCode("ROLE_VIEW");
        adminRole.getPermissions().add(p1);

        when(permissionRepository.findAllById(any())).thenReturn(List.of(p2));
        var res = roles.assignPermissions(2L, Set.of(12L));
        assertEquals(1, res.permissions().size());
        assertEquals("ROLE_VIEW", res.permissions().get(0).code());

        when(permissionRepository.findAllById(any())).thenReturn(List.of());
        assertThrows(ResourceNotFoundException.class, () -> roles.assignPermissions(2L, Set.of(999L)));
    }

    @Test
    void protectedPermissionsCannotBeDeleted() {
        PermissionServiceImpl permissions = new PermissionServiceImpl(permissionRepository);
        Permission p = new Permission();
        ReflectionTestUtils.setField(p, "id", 11L);
        p.setCode("USER_VIEW");
        when(permissionRepository.findById(11L)).thenReturn(Optional.of(p));
        assertEquals("SYSTEM_PERMISSION_PROTECTED",
                assertThrows(BusinessRuleException.class, () -> permissions.delete(11L)).getErrorCode());
        verify(permissionRepository, never()).delete(any());

        Permission custom = new Permission();
        ReflectionTestUtils.setField(custom, "id", 30L);
        custom.setCode("CUSTOM_PERM");
        when(permissionRepository.findById(30L)).thenReturn(Optional.of(custom));
        permissions.delete(30L);
        verify(permissionRepository).removeFromAllRoles(30L);
        verify(permissionRepository).delete(custom);
    }
}
