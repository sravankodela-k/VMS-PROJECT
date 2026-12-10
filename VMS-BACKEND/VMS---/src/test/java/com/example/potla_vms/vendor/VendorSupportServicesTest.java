package com.example.potla_vms.vendor;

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

import java.time.LocalDate;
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
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.security.AuthenticatedUser;
import com.example.potla_vms.common.storage.FileStorageService;
import com.example.potla_vms.support.ClientFixtures;
import com.example.potla_vms.support.TestFixtures;
import com.example.potla_vms.support.VendorFixtures;
import com.example.potla_vms.vendor.dto.AgreementRequest;
import com.example.potla_vms.vendor.dto.DocumentReviewRequest;
import com.example.potla_vms.vendor.dto.VendorUserCreateRequest;
import com.example.potla_vms.vendor.dto.VendorUserUpdateRequest;
import com.example.potla_vms.vendor.entity.AgreementStatus;
import com.example.potla_vms.vendor.entity.DocumentReviewStatus;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorAgreement;
import com.example.potla_vms.vendor.entity.VendorDocument;
import com.example.potla_vms.vendor.entity.VendorDocumentType;
import com.example.potla_vms.vendor.entity.VendorStatus;
import com.example.potla_vms.vendor.entity.VendorUser;
import com.example.potla_vms.vendor.repository.VendorAgreementRepository;
import com.example.potla_vms.vendor.repository.VendorDocumentRepository;
import com.example.potla_vms.vendor.repository.VendorRepository;
import com.example.potla_vms.vendor.repository.VendorUserRepository;
import com.example.potla_vms.vendor.service.VendorAccess;
import com.example.potla_vms.vendor.service.VendorAccessServiceImpl;
import com.example.potla_vms.vendor.service.VendorAccountAccessGuard;
import com.example.potla_vms.vendor.service.VendorDocumentService;
import com.example.potla_vms.vendor.service.VendorNotifier;
import com.example.potla_vms.vendor.service.impl.VendorAgreementServiceImpl;
import com.example.potla_vms.vendor.service.impl.VendorDocumentServiceImpl;
import com.example.potla_vms.vendor.service.impl.VendorUserServiceImpl;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VendorSupportServicesTest {

    @Mock VendorRepository vendorRepository;
    @Mock VendorUserRepository vendorUserRepository;
    @Mock VendorDocumentRepository documentRepository;
    @Mock VendorAgreementRepository agreementRepository;
    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;
    @Mock SessionService sessionService;
    @Mock FileStorageService storage;
    @Mock AuditLogService audit;
    @Mock VendorNotifier notifier;

    private final VendorAccess staff = new VendorAccess(5L, true, 1L, "boss@vms.test", false);
    private final VendorAccess owner = new VendorAccess(5L, false, 9L, "owner@tb.test", true);
    private Vendor vendor;
    private Role vendorRole;

    @BeforeEach
    void setUp() {
        vendor = VendorFixtures.vendor(5, VendorStatus.PENDING);
        vendorRole = TestFixtures.role(3, RoleNames.VENDOR, true);
        when(vendorRepository.findById(5L)).thenReturn(Optional.of(vendor));
        when(userRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(vendorUserRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(documentRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(agreementRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(roleRepository.findByName(RoleNames.VENDOR)).thenReturn(Optional.of(vendorRole));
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

    private VendorUser mapping(long userId, long vendorId, boolean admin) {
        User u = TestFixtures.user(userId, "u" + userId + "@tb.test", vendorRole, "x");
        Vendor v = vendorId == 5 ? vendor : VendorFixtures.vendor(vendorId, VendorStatus.APPROVED);
        VendorUser vu = new VendorUser();
        ReflectionTestUtils.setField(vu, "id", userId);
        vu.setUser(u);
        vu.setVendor(v);
        vu.setVendorAdmin(admin);
        return vu;
    }

    // ------------------------------------------------------------ access resolution

    @Test
    void staffNeedsThePermissionAndClientUsersNeverReachVendorData() {
        var access = new VendorAccessServiceImpl(userRepository, vendorUserRepository);
        User employee = TestFixtures.user(1, "staff@vms.test", TestFixtures.role(2, RoleNames.ADMIN, true), "x");
        when(userRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(vendorUserRepository.findByUser_Id(1L)).thenReturn(Optional.empty());
        signInAs(1, "VENDOR_VIEW");
        assertTrue(access.forRead("5").staff());
        assertEquals("ACCESS_DENIED", assertThrows(ForbiddenOperationException.class, () -> access.forWrite("5")).getErrorCode());
        assertEquals("ACCESS_DENIED", assertThrows(ForbiddenOperationException.class, () -> access.forUsers("5", true)).getErrorCode());
        assertEquals("NOT_A_VENDOR_USER", assertThrows(ForbiddenOperationException.class, () -> access.forRead("me")).getErrorCode());
        assertThrows(ResourceNotFoundException.class, () -> access.forRead("abc"));

        // a client user, even if (mis)granted the authority, is refused
        User clientUser = TestFixtures.user(2, "c@acme.test", TestFixtures.role(4, RoleNames.CLIENT, true), "x");
        clientUser.setClientId(77L);
        when(userRepository.findById(2L)).thenReturn(Optional.of(clientUser));
        when(vendorUserRepository.findByUser_Id(2L)).thenReturn(Optional.empty());
        signInAs(2, "VENDOR_VIEW");
        assertEquals("ACCESS_DENIED", assertThrows(ForbiddenOperationException.class, () -> access.forRead("5")).getErrorCode());
    }

    @Test
    void vendorUsersReachOnlyTheirOwnAgencyAndOnlyAdministratorsMayWrite() {
        var access = new VendorAccessServiceImpl(userRepository, vendorUserRepository);
        when(userRepository.findById(9L)).thenReturn(Optional.of(mapping(9, 5, true).getUser()));
        when(userRepository.findById(10L)).thenReturn(Optional.of(mapping(10, 5, false).getUser()));
        when(vendorUserRepository.findByUser_Id(9L)).thenReturn(Optional.of(mapping(9, 5, true)));
        when(vendorUserRepository.findByUser_Id(10L)).thenReturn(Optional.of(mapping(10, 5, false)));

        signInAs(9);
        VendorAccess admin = access.forWrite("me");
        assertEquals(5L, admin.vendorId());
        assertTrue(admin.vendorAdmin());
        assertFalse(admin.staff());
        assertEquals("ACCESS_DENIED", assertThrows(ForbiddenOperationException.class, () -> access.forRead("6")).getErrorCode());

        signInAs(10);
        assertEquals(5L, access.forRead("me").vendorId());
        assertEquals("VENDOR_ADMIN_REQUIRED", assertThrows(ForbiddenOperationException.class, () -> access.forWrite("me")).getErrorCode());
        assertEquals("VENDOR_ADMIN_REQUIRED", assertThrows(ForbiddenOperationException.class, () -> access.forUsers("5", false)).getErrorCode());
    }

    // ------------------------------------------------------------ vendor users

    private VendorUserServiceImpl users() {
        return new VendorUserServiceImpl(vendorRepository, vendorUserRepository, userRepository, roleRepository,
                new BCryptPasswordEncoder(4), sessionService, audit);
    }

    @Test
    void createsAnAgencyUserMappedToTheVendorWithAForcedPasswordChange() {
        var response = users().create(owner, new VendorUserCreateRequest("Rita Recruiter", "Rita@TB.test", "", "Str0ng!Pass", false));
        assertEquals("rita@tb.test", response.email());
        assertFalse(response.vendorAdmin());
        assertTrue(response.mustChangePassword());
        verify(audit).record("VENDOR", 5L, "USER_ADDED", null, null, "rita@tb.test");

        when(userRepository.existsByEmailIgnoreCase("dup@tb.test")).thenReturn(true);
        assertEquals("EMAIL_ALREADY_EXISTS", assertThrows(DuplicateResourceException.class,
                () -> users().create(owner, new VendorUserCreateRequest("D", "dup@tb.test", null, "Str0ng!Pass", false))).getErrorCode());
    }

    @Test
    void theAgencyAlwaysKeepsAnActiveAdministrator() {
        VendorUser admin = mapping(9, 5, true);
        VendorUser admin2 = mapping(12, 5, true);
        when(vendorUserRepository.findByUser_IdAndVendor_Id(9L, 5L)).thenReturn(Optional.of(admin));
        when(vendorUserRepository.findByUser_IdAndVendor_Id(12L, 5L)).thenReturn(Optional.of(admin2));
        when(vendorUserRepository.countByVendor_IdAndVendorAdminTrueAndUser_Status(5L, UserStatus.ACTIVE)).thenReturn(1L);

        assertEquals("CANNOT_DEACTIVATE_SELF", assertThrows(BusinessRuleException.class,
                () -> users().changeStatus(owner, 9L, UserStatus.INACTIVE)).getErrorCode());
        assertEquals("LAST_VENDOR_ADMIN", assertThrows(BusinessRuleException.class,
                () -> users().changeStatus(staff, 12L, UserStatus.INACTIVE)).getErrorCode());
        assertEquals("LAST_VENDOR_ADMIN", assertThrows(BusinessRuleException.class,
                () -> users().update(owner, 12L, new VendorUserUpdateRequest("Admin 2", null, false))).getErrorCode());

        when(vendorUserRepository.countByVendor_IdAndVendorAdminTrueAndUser_Status(5L, UserStatus.ACTIVE)).thenReturn(2L);
        users().changeStatus(owner, 12L, UserStatus.INACTIVE);
        assertEquals(UserStatus.INACTIVE, admin2.getUser().getStatus());
        verify(sessionService).revokeAllForUser(12L, "ACCOUNT_DEACTIVATED", null);
    }

    @Test
    void passwordResetAndForeignUsersAreHandledSafely() {
        VendorUser colleague = mapping(11, 5, false);
        when(vendorUserRepository.findByUser_IdAndVendor_Id(11L, 5L)).thenReturn(Optional.of(colleague));
        users().resetPassword(owner, 11L, "T3mp!Passw0rd");
        assertTrue(new BCryptPasswordEncoder(4).matches("T3mp!Passw0rd", colleague.getUser().getPasswordHash()));
        assertTrue(colleague.getUser().isMustChangePassword());
        verify(sessionService).revokeAllForUser(11L, "PASSWORD_RESET_BY_ADMIN", null);

        VendorUser me = mapping(9, 5, true);
        when(vendorUserRepository.findByUser_IdAndVendor_Id(9L, 5L)).thenReturn(Optional.of(me));
        assertEquals("USE_CHANGE_PASSWORD", assertThrows(BusinessRuleException.class,
                () -> users().resetPassword(owner, 9L, "T3mp!Passw0rd")).getErrorCode());

        when(vendorUserRepository.findByUser_IdAndVendor_Id(77L, 5L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> users().update(owner, 77L, new VendorUserUpdateRequest("X", null, false)));
    }

    // ------------------------------------------------------------ agreements

    private VendorAgreementServiceImpl agreements() {
        return new VendorAgreementServiceImpl(vendorRepository, agreementRepository, audit);
    }

    private AgreementRequest agreementRequest(String number, LocalDate from, LocalDate to) {
        return new AgreementRequest(number, "Empanelment Agreement 2026", from, to, 90, "Standard terms");
    }

    @Test
    void agreementsAreCreatedUppercasedAndValidated() {
        var created = agreements().create(5L, agreementRequest("ag/2026/001", LocalDate.of(2026, 1, 1), LocalDate.of(2027, 1, 1)));
        assertEquals("AG/2026/001", created.agreementNumber());
        assertEquals("ACTIVE", created.status());
        assertEquals(90, created.replacementGuaranteeDays());
        verify(audit).record("VENDOR", 5L, "AGREEMENT_ADDED", null, "AG/2026/001", "Empanelment Agreement 2026");

        assertEquals("INVALID_AGREEMENT_DATES", assertThrows(BusinessRuleException.class,
                () -> agreements().create(5L, agreementRequest("AG-2", LocalDate.of(2026, 5, 1), LocalDate.of(2026, 4, 1)))).getErrorCode());
        when(agreementRepository.existsByAgreementNumberIgnoreCase("AG-3")).thenReturn(true);
        assertEquals("AGREEMENT_NUMBER_EXISTS", assertThrows(DuplicateResourceException.class,
                () -> agreements().create(5L, agreementRequest("ag-3", LocalDate.of(2026, 1, 1), null))).getErrorCode());
    }

    @Test
    void anActiveAgreementPastItsExpiryDateIsReportedAsExpired() {
        VendorAgreement expired = new VendorAgreement();
        expired.setVendor(vendor);
        expired.setAgreementNumber("OLD-1");
        expired.setTitle("Old");
        expired.setEffectiveDate(LocalDate.now().minusYears(2));
        expired.setExpiryDate(LocalDate.now().minusDays(1));
        when(agreementRepository.findByVendor_IdOrderByEffectiveDateDescIdDesc(5L)).thenReturn(List.of(expired));
        assertEquals("EXPIRED", agreements().list(owner).get(0).status());
    }

    @Test
    void agreementsCanBeTerminatedOnceAndThenAreReadOnly() {
        VendorAgreement a = new VendorAgreement();
        ReflectionTestUtils.setField(a, "id", 3L);
        a.setVendor(vendor);
        a.setAgreementNumber("AG-1");
        a.setTitle("T");
        a.setEffectiveDate(LocalDate.of(2026, 1, 1));
        when(agreementRepository.findByIdAndVendor_Id(3L, 5L)).thenReturn(Optional.of(a));

        var done = agreements().terminate(5L, 3L, "Breach of terms");
        assertEquals("TERMINATED", done.status());
        assertNotNull(a.getTerminatedAt());
        assertEquals("AGREEMENT_TERMINATED", assertThrows(BusinessRuleException.class, () -> agreements().terminate(5L, 3L, "Again please")).getErrorCode());
        assertEquals(AgreementStatus.TERMINATED, a.getStatus());
        assertEquals("AGREEMENT_TERMINATED", assertThrows(BusinessRuleException.class,
                () -> agreements().update(5L, 3L, agreementRequest("AG-1", LocalDate.of(2026, 1, 1), null))).getErrorCode());
        assertThrows(ResourceNotFoundException.class, () -> agreements().terminate(5L, 99L, "Missing agreement"));
    }

    // ------------------------------------------------------------ documents

    private VendorDocumentServiceImpl documents() {
        return new VendorDocumentServiceImpl(vendorRepository, documentRepository, storage, audit, notifier, TestFixtures.props());
    }

    private VendorDocument document(long id, DocumentReviewStatus status) {
        VendorDocument d = new VendorDocument();
        ReflectionTestUtils.setField(d, "id", id);
        d.setVendor(vendor);
        d.setDocumentType(VendorDocumentType.BANK_PROOF);
        d.setFileName("cheque.pdf");
        d.setStorageKey("vendors/5/cheque.pdf");
        d.setContentType("application/pdf");
        d.setSizeBytes(100);
        d.setReviewStatus(status);
        return d;
    }

    @Test
    void ownersMayOnlyDeleteUnverifiedDocumentsOfAPendingOrRejectedVendor() {
        VendorDocument pending = document(1, DocumentReviewStatus.PENDING);
        VendorDocument verified = document(2, DocumentReviewStatus.VERIFIED);
        when(documentRepository.findByIdAndVendor_Id(1L, 5L)).thenReturn(Optional.of(pending));
        when(documentRepository.findByIdAndVendor_Id(2L, 5L)).thenReturn(Optional.of(verified));

        assertEquals("DOCUMENT_LOCKED", assertThrows(BusinessRuleException.class, () -> documents().delete(owner, 2L)).getErrorCode());
        documents().delete(owner, 1L);
        verify(documentRepository).delete(pending);
        verify(storage).delete("vendors/5/cheque.pdf");

        vendor.setStatus(VendorStatus.APPROVED);
        documents().delete(staff, 2L);
        verify(documentRepository).delete(verified);
    }

    @Test
    void rejectingADocumentNeedsARemarkAndNotifiesTheVendor() {
        VendorDocument doc = document(1, DocumentReviewStatus.PENDING);
        when(documentRepository.findByIdAndVendor_Id(1L, 5L)).thenReturn(Optional.of(doc));
        assertEquals("REMARK_REQUIRED", assertThrows(BusinessRuleException.class,
                () -> documents().review(5L, 1L, new DocumentReviewRequest(DocumentReviewStatus.REJECTED, " "))).getErrorCode());
        assertEquals("INVALID_REVIEW_STATUS", assertThrows(BusinessRuleException.class,
                () -> documents().review(5L, 1L, new DocumentReviewRequest(DocumentReviewStatus.PENDING, "x"))).getErrorCode());

        assertEquals("REJECTED", documents().review(5L, 1L, new DocumentReviewRequest(DocumentReviewStatus.REJECTED, "Name does not match")).reviewStatus());
        verify(notifier).inApp(eq(5L), eq("DOCUMENT_REJECTED"), anyString(), anyString(), eq("/agency"));
        documents().review(5L, 1L, new DocumentReviewRequest(DocumentReviewStatus.VERIFIED, null));
        assertEquals(DocumentReviewStatus.VERIFIED, doc.getReviewStatus());
    }

    @Test
    void uploadChecksTheRealFileContentAndStaffDownloadsAreAudited() {
        when(storage.store(any(), anyString(), anyString())).thenReturn("vendors/5/new.pdf");
        var good = new MockMultipartFile("file", "agreement.pdf", "application/pdf", ClientFixtures.pdfBytes());
        assertEquals("AGREEMENT", documents().upload(owner, good, "agreement").documentType());
        var fake = new MockMultipartFile("file", "agreement.pdf", "application/pdf", "<html>".getBytes());
        assertEquals("FILE_CONTENT_MISMATCH", assertThrows(BusinessRuleException.class, () -> documents().upload(owner, fake, "AGREEMENT")).getErrorCode());
        assertThrows(BusinessRuleException.class, () -> documents().upload(owner, good, "PASSPORT"));

        VendorDocument doc = document(1, DocumentReviewStatus.PENDING);
        when(documentRepository.findByIdAndVendor_Id(1L, 5L)).thenReturn(Optional.of(doc));
        when(storage.load("vendors/5/cheque.pdf")).thenReturn(new ByteArrayResource(new byte[]{1}));
        VendorDocumentService.Download d = documents().download(owner, 1L);
        assertEquals("cheque.pdf", d.fileName());
        verify(audit, never()).record(anyString(), any(), eq("DOCUMENT_DOWNLOADED"), any(), any(), any());
        documents().download(staff, 1L);
        verify(audit).record("VENDOR", 5L, "DOCUMENT_DOWNLOADED", null, "BANK_PROOF", "cheque.pdf");
    }

    // ------------------------------------------------------------ sign-in guard

    @Test
    void usersOfSuspendedOrBlacklistedVendorsCannotSignIn() {
        var guard = new VendorAccountAccessGuard(vendorUserRepository);
        User teamMember = TestFixtures.user(1, "t@vms.test", TestFixtures.role(2, RoleNames.ADMIN, true), "x");
        when(vendorUserRepository.findByUser_Id(1L)).thenReturn(Optional.empty());
        guard.assertCanSignIn(teamMember);

        VendorUser vu = mapping(9, 5, true);
        when(vendorUserRepository.findByUser_Id(9L)).thenReturn(Optional.of(vu));
        for (VendorStatus ok : List.of(VendorStatus.PENDING, VendorStatus.APPROVED, VendorStatus.REJECTED)) {
            vendor.setStatus(ok);
            guard.assertCanSignIn(vu.getUser());
        }
        vendor.setStatus(VendorStatus.SUSPENDED);
        assertEquals("VENDOR_SUSPENDED", assertThrows(ForbiddenOperationException.class, () -> guard.assertCanSignIn(vu.getUser())).getErrorCode());
        vendor.setStatus(VendorStatus.BLACKLISTED);
        assertEquals("VENDOR_BLACKLISTED", assertThrows(ForbiddenOperationException.class, () -> guard.assertCanSignIn(vu.getUser())).getErrorCode());
    }
}
