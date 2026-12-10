package com.example.potla_vms.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.potla_vms.auth.entity.Role;
import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.auth.repository.RoleRepository;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.auth.service.SessionService;
import com.example.potla_vms.client.dto.ClientUserCreateRequest;
import com.example.potla_vms.client.dto.ClientUserUpdateRequest;
import com.example.potla_vms.client.dto.ContactRequest;
import com.example.potla_vms.client.dto.DocumentReviewRequest;
import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.entity.ClientContact;
import com.example.potla_vms.client.entity.ClientDocument;
import com.example.potla_vms.client.entity.ClientStatus;
import com.example.potla_vms.client.entity.ContactType;
import com.example.potla_vms.client.entity.DocumentType;
import com.example.potla_vms.client.entity.ReviewStatus;
import com.example.potla_vms.client.repository.ClientContactRepository;
import com.example.potla_vms.client.repository.ClientDocumentRepository;
import com.example.potla_vms.client.repository.ClientRepository;
import com.example.potla_vms.client.service.ClientAccess;
import com.example.potla_vms.client.service.ClientAccessServiceImpl;
import com.example.potla_vms.client.service.ClientAccountAccessGuard;
import com.example.potla_vms.client.service.ClientDocumentService;
import com.example.potla_vms.client.service.ClientNotifier;
import com.example.potla_vms.client.service.impl.ClientContactServiceImpl;
import com.example.potla_vms.client.service.impl.ClientDocumentServiceImpl;
import com.example.potla_vms.client.service.impl.ClientUserServiceImpl;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.security.AuthenticatedUser;
import com.example.potla_vms.common.storage.FileStorageService;
import com.example.potla_vms.support.ClientFixtures;
import com.example.potla_vms.support.TestFixtures;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ClientSupportServicesTest {

    @Mock ClientRepository clientRepository;
    @Mock ClientContactRepository contactRepository;
    @Mock ClientDocumentRepository documentRepository;
    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;
    @Mock SessionService sessionService;
    @Mock FileStorageService storage;
    @Mock AuditLogService audit;
    @Mock ClientNotifier notifier;

    private final ClientAccess staff = new ClientAccess(5L, true, 1L, "boss@vms.test");
    private final ClientAccess owner = new ClientAccess(5L, false, 9L, "owner@acme.test");
    private Client client;
    private Role clientRole;

    @BeforeEach
    void setUp() {
        client = ClientFixtures.client(5, ClientStatus.PENDING);
        clientRole = TestFixtures.role(4, RoleNames.CLIENT, true);
        when(clientRepository.findById(5L)).thenReturn(Optional.of(client));
        when(userRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(contactRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(documentRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(roleRepository.findByName(RoleNames.CLIENT)).thenReturn(Optional.of(clientRole));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void signInAs(long userId, String... authorities) {
        var principal = new AuthenticatedUser(userId, "u" + userId + "@test", "User " + userId, "X", "s");
        var granted = java.util.Arrays.stream(authorities).map(SimpleGrantedAuthority::new).toList();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, granted));
    }

    // ------------------------------------------------------------ access resolution

    private User companyUser(long id, long clientId, boolean admin) {
        User u = TestFixtures.user(id, "u" + id + "@acme.test", clientRole, "x");
        u.setClientId(clientId);
        u.setClientAdmin(admin);
        return u;
    }

    @Test
    void staffNeedsThePermissionClientUsersNeedOnlyToBelongToTheCompany() {
        var access = new ClientAccessServiceImpl(userRepository);
        // staff with CLIENT_VIEW can read client 5 but not write
        User employee = TestFixtures.user(1, "staff@vms.test", TestFixtures.role(2, RoleNames.ADMIN, true), "x");
        when(userRepository.findById(1L)).thenReturn(Optional.of(employee));
        signInAs(1, "CLIENT_VIEW");
        ClientAccess read = access.forRead("5");
        assertTrue(read.staff());
        assertEquals(5L, read.clientId());
        assertEquals("ACCESS_DENIED", assertThrows(ForbiddenOperationException.class, () -> access.forWrite("5")).getErrorCode());
        assertEquals("ACCESS_DENIED", assertThrows(ForbiddenOperationException.class, () -> access.forUsers("5", true)).getErrorCode());
        // "me" makes no sense for staff
        assertEquals("NOT_A_CLIENT_USER", assertThrows(ForbiddenOperationException.class, () -> access.forRead("me")).getErrorCode());
        // bad reference
        assertThrows(ResourceNotFoundException.class, () -> access.forRead("abc"));
    }

    @Test
    void clientUsersReachOnlyTheirOwnCompanyAndOnlyAdminsMayWrite() {
        var access = new ClientAccessServiceImpl(userRepository);
        when(userRepository.findById(9L)).thenReturn(Optional.of(companyUser(9, 5, true)));
        when(userRepository.findById(10L)).thenReturn(Optional.of(companyUser(10, 5, false)));
        signInAs(9);
        assertEquals(5L, access.forWrite("me").clientId());
        assertFalse(access.forWrite("5").staff());
        assertEquals("ACCESS_DENIED", assertThrows(ForbiddenOperationException.class, () -> access.forRead("6")).getErrorCode());

        signInAs(10);
        assertEquals(5L, access.forRead("me").clientId());
        assertEquals("CLIENT_ADMIN_REQUIRED", assertThrows(ForbiddenOperationException.class, () -> access.forWrite("me")).getErrorCode());
        assertEquals("CLIENT_ADMIN_REQUIRED", assertThrows(ForbiddenOperationException.class, () -> access.forUsers("me", false)).getErrorCode());
    }

    // ------------------------------------------------------------ contacts

    private ClientContact contact(long id, boolean primary) {
        ClientContact c = new ClientContact();
        ReflectionTestUtils.setField(c, "id", id);
        c.setClient(client);
        c.setName("C" + id);
        c.setContactType(ContactType.GENERAL);
        c.setEmail("c" + id + "@acme.test");
        c.setPhone("9999999999");
        c.setPrimaryContact(primary);
        return c;
    }

    private ContactRequest contactRequest(boolean primary) {
        return new ContactRequest(ContactType.HR, "Hari HR", "HR Head", "Hari@Acme.test", "+91 90000 00000", primary);
    }

    @Test
    void firstContactBecomesPrimaryAndANewPrimaryReplacesTheOldOne() {
        ClientContactServiceImpl service = new ClientContactServiceImpl(clientRepository, contactRepository);
        when(contactRepository.findByClient_IdOrderByPrimaryContactDescNameAsc(5L)).thenReturn(List.of());
        assertTrue(service.create(owner, contactRequest(false)).primaryContact());

        ClientContact existing = contact(1, true);
        when(contactRepository.findByClient_IdOrderByPrimaryContactDescNameAsc(5L)).thenReturn(List.of(existing));
        var added = service.create(owner, contactRequest(true));
        assertTrue(added.primaryContact());
        assertFalse(existing.isPrimaryContact());
        assertEquals("hari@acme.test", added.email());
    }

    @Test
    void thePrimaryContactCannotBeDemotedOrDeleted() {
        ClientContactServiceImpl service = new ClientContactServiceImpl(clientRepository, contactRepository);
        ClientContact primary = contact(1, true);
        ClientContact other = contact(2, false);
        when(contactRepository.findByIdAndClient_Id(1L, 5L)).thenReturn(Optional.of(primary));
        when(contactRepository.findByIdAndClient_Id(2L, 5L)).thenReturn(Optional.of(other));
        when(contactRepository.findByClient_IdOrderByPrimaryContactDescNameAsc(5L)).thenReturn(List.of(primary, other));

        assertEquals("PRIMARY_CONTACT_REQUIRED", assertThrows(BusinessRuleException.class,
                () -> service.update(owner, 1L, contactRequest(false))).getErrorCode());
        assertEquals("PRIMARY_CONTACT_REQUIRED", assertThrows(BusinessRuleException.class,
                () -> service.delete(owner, 1L)).getErrorCode());

        service.update(owner, 2L, contactRequest(true));
        assertTrue(other.isPrimaryContact());
        assertFalse(primary.isPrimaryContact());
        service.delete(owner, 1L);
        verify(contactRepository).delete(primary);
    }

    @Test
    void suspendedClientsCannotChangeContacts() {
        client.setStatus(ClientStatus.SUSPENDED);
        ClientContactServiceImpl service = new ClientContactServiceImpl(clientRepository, contactRepository);
        assertEquals("CLIENT_SUSPENDED", assertThrows(BusinessRuleException.class,
                () -> service.create(owner, contactRequest(false))).getErrorCode());
    }

    // ------------------------------------------------------------ client users

    private ClientUserServiceImpl users() {
        return new ClientUserServiceImpl(clientRepository, userRepository, roleRepository, new BCryptPasswordEncoder(4),
                sessionService, audit);
    }

    @Test
    void createsACompanyUserLinkedToTheClientWithAForcedPasswordChange() {
        var response = users().create(owner, new ClientUserCreateRequest("Ravi Interviewer", "Ravi@Acme.test", "", "Str0ng!Pass", false));
        assertEquals("ravi@acme.test", response.email());
        assertEquals(5L, response.clientId());
        assertFalse(response.clientAdmin());
        assertTrue(response.mustChangePassword());
        assertEquals("CLIENT", response.roleName());
        verify(audit).record("CLIENT", 5L, "USER_ADDED", null, null, "ravi@acme.test");
    }

    @Test
    void duplicateEmailAndForeignUsersAreRefused() {
        when(userRepository.existsByEmailIgnoreCase("dup@acme.test")).thenReturn(true);
        assertEquals("EMAIL_ALREADY_EXISTS", assertThrows(DuplicateResourceException.class,
                () -> users().create(owner, new ClientUserCreateRequest("D", "dup@acme.test", null, "Str0ng!Pass", false))).getErrorCode());

        when(userRepository.findByIdAndClientId(77L, 5L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> users().update(owner, 77L, new ClientUserUpdateRequest("X", null, false)));
    }

    @Test
    void theCompanyAlwaysKeepsAnActiveAdministrator() {
        User admin = companyUser(9, 5, true);
        User admin2 = companyUser(12, 5, true);
        when(userRepository.findByIdAndClientId(9L, 5L)).thenReturn(Optional.of(admin));
        when(userRepository.findByIdAndClientId(12L, 5L)).thenReturn(Optional.of(admin2));
        when(userRepository.countByClientIdAndClientAdminTrueAndStatus(5L, UserStatus.ACTIVE)).thenReturn(1L);

        // cannot deactivate yourself
        assertEquals("CANNOT_DEACTIVATE_SELF", assertThrows(BusinessRuleException.class,
                () -> users().changeStatus(owner, 9L, UserStatus.INACTIVE)).getErrorCode());
        // cannot remove the last active admin (by staff, or by demotion)
        assertEquals("LAST_CLIENT_ADMIN", assertThrows(BusinessRuleException.class,
                () -> users().changeStatus(staff, 12L, UserStatus.INACTIVE)).getErrorCode());
        assertEquals("LAST_CLIENT_ADMIN", assertThrows(BusinessRuleException.class,
                () -> users().update(owner, 12L, new ClientUserUpdateRequest("Admin 2", null, false))).getErrorCode());

        // with two admins deactivation works and signs the user out everywhere
        when(userRepository.countByClientIdAndClientAdminTrueAndStatus(5L, UserStatus.ACTIVE)).thenReturn(2L);
        users().changeStatus(owner, 12L, UserStatus.INACTIVE);
        assertEquals(UserStatus.INACTIVE, admin2.getStatus());
        verify(sessionService).revokeAllForUser(12L, "ACCOUNT_DEACTIVATED", null);
    }

    @Test
    void passwordResetSetsATemporaryPasswordButNotForYourself() {
        User colleague = companyUser(11, 5, false);
        when(userRepository.findByIdAndClientId(11L, 5L)).thenReturn(Optional.of(colleague));
        users().resetPassword(owner, 11L, "T3mp!Passw0rd");
        assertTrue(new BCryptPasswordEncoder(4).matches("T3mp!Passw0rd", colleague.getPasswordHash()));
        assertTrue(colleague.isMustChangePassword());
        verify(sessionService).revokeAllForUser(11L, "PASSWORD_RESET_BY_ADMIN", null);

        User me = companyUser(9, 5, true);
        when(userRepository.findByIdAndClientId(9L, 5L)).thenReturn(Optional.of(me));
        assertEquals("USE_CHANGE_PASSWORD", assertThrows(BusinessRuleException.class,
                () -> users().resetPassword(owner, 9L, "T3mp!Passw0rd")).getErrorCode());
    }

    // ------------------------------------------------------------ documents

    private ClientDocumentServiceImpl documents() {
        return new ClientDocumentServiceImpl(clientRepository, documentRepository, storage, audit, notifier, TestFixtures.props());
    }

    private ClientDocument document(long id, ReviewStatus status) {
        ClientDocument d = new ClientDocument();
        ReflectionTestUtils.setField(d, "id", id);
        d.setClient(client);
        d.setDocumentType(DocumentType.PAN_CARD);
        d.setFileName("pan.pdf");
        d.setStorageKey("clients/5/pan.pdf");
        d.setContentType("application/pdf");
        d.setSizeBytes(100);
        d.setReviewStatus(status);
        return d;
    }

    @Test
    void ownersMayOnlyDeleteUnverifiedDocumentsOfAPendingOrRejectedCompany() {
        ClientDocument pending = document(1, ReviewStatus.PENDING);
        ClientDocument verified = document(2, ReviewStatus.VERIFIED);
        when(documentRepository.findByIdAndClient_Id(1L, 5L)).thenReturn(Optional.of(pending));
        when(documentRepository.findByIdAndClient_Id(2L, 5L)).thenReturn(Optional.of(verified));

        assertEquals("DOCUMENT_LOCKED", assertThrows(BusinessRuleException.class, () -> documents().delete(owner, 2L)).getErrorCode());
        documents().delete(owner, 1L);
        verify(documentRepository).delete(pending);
        verify(storage).delete("clients/5/pan.pdf");

        client.setStatus(ClientStatus.APPROVED);
        ClientDocument another = document(3, ReviewStatus.PENDING);
        when(documentRepository.findByIdAndClient_Id(3L, 5L)).thenReturn(Optional.of(another));
        assertEquals("DOCUMENT_LOCKED", assertThrows(BusinessRuleException.class, () -> documents().delete(owner, 3L)).getErrorCode());
        documents().delete(staff, 2L); // staff can always remove
        verify(documentRepository).delete(verified);
    }

    @Test
    void rejectingADocumentNeedsARemarkAndNotifiesTheClient() {
        ClientDocument doc = document(1, ReviewStatus.PENDING);
        when(documentRepository.findByIdAndClient_Id(1L, 5L)).thenReturn(Optional.of(doc));

        assertEquals("REMARK_REQUIRED", assertThrows(BusinessRuleException.class,
                () -> documents().review(5L, 1L, new DocumentReviewRequest(ReviewStatus.REJECTED, "  "))).getErrorCode());
        assertEquals("INVALID_REVIEW_STATUS", assertThrows(BusinessRuleException.class,
                () -> documents().review(5L, 1L, new DocumentReviewRequest(ReviewStatus.PENDING, "x"))).getErrorCode());

        var response = documents().review(5L, 1L, new DocumentReviewRequest(ReviewStatus.REJECTED, "Blurry scan"));
        assertEquals("REJECTED", response.reviewStatus());
        assertEquals("Blurry scan", doc.getReviewRemark());
        assertNotNull(doc.getReviewedAt());
        verify(notifier).inApp(eq(5L), eq("DOCUMENT_REJECTED"), anyString(), anyString(), eq("/company"));

        documents().review(5L, 1L, new DocumentReviewRequest(ReviewStatus.VERIFIED, null));
        assertEquals(ReviewStatus.VERIFIED, doc.getReviewStatus());
    }

    @Test
    void uploadValidatesTheFileAndStoresIt() {
        when(storage.store(any(), anyString(), anyString())).thenReturn("clients/5/new.pdf");
        var file = new MockMultipartFile("file", "pan.pdf", "application/pdf", ClientFixtures.pdfBytes());
        var response = documents().upload(owner, file, "pan_card");
        assertEquals("PAN_CARD", response.documentType());
        assertEquals("PENDING", response.reviewStatus());
        verify(audit).record("CLIENT", 5L, "DOCUMENT_UPLOADED", null, "PAN_CARD", "pan.pdf");

        var script = new MockMultipartFile("file", "evil.pdf", "application/pdf", "<script>".getBytes());
        assertEquals("FILE_CONTENT_MISMATCH", assertThrows(BusinessRuleException.class,
                () -> documents().upload(owner, script, "PAN_CARD")).getErrorCode());
        assertThrows(BusinessRuleException.class, () -> documents().upload(owner, file, "PASSPORT"));
    }

    @Test
    void staffDownloadsAreAuditedButOwnersOwnDownloadsAreNot() {
        ClientDocument doc = document(1, ReviewStatus.PENDING);
        when(documentRepository.findByIdAndClient_Id(1L, 5L)).thenReturn(Optional.of(doc));
        when(storage.load("clients/5/pan.pdf")).thenReturn(new ByteArrayResource(new byte[]{1, 2, 3}));

        ClientDocumentService.Download d = documents().download(owner, 1L);
        assertEquals("pan.pdf", d.fileName());
        verify(audit, never()).record(anyString(), any(), eq("DOCUMENT_DOWNLOADED"), any(), any(), any());

        documents().download(staff, 1L);
        verify(audit).record("CLIENT", 5L, "DOCUMENT_DOWNLOADED", null, "PAN_CARD", "pan.pdf");
    }

    // ------------------------------------------------------------ sign-in guard

    @Test
    void usersOfASuspendedClientCannotSignInButPendingAndRejectedClientsCan() {
        ClientAccountAccessGuard guard = new ClientAccountAccessGuard(clientRepository);
        User teamMember = TestFixtures.user(1, "t@vms.test", TestFixtures.role(2, RoleNames.ADMIN, true), "x");
        guard.assertCanSignIn(teamMember); // no client: always fine

        User employee = companyUser(9, 5, true);
        for (ClientStatus ok : List.of(ClientStatus.PENDING, ClientStatus.APPROVED, ClientStatus.REJECTED)) {
            client.setStatus(ok);
            guard.assertCanSignIn(employee);
        }
        client.setStatus(ClientStatus.SUSPENDED);
        assertEquals("CLIENT_SUSPENDED", assertThrows(ForbiddenOperationException.class, () -> guard.assertCanSignIn(employee)).getErrorCode());
    }
}
