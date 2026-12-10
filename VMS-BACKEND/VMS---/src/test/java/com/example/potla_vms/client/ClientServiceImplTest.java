package com.example.potla_vms.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.auth.service.SessionService;
import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.entity.ClientStatus;
import com.example.potla_vms.client.entity.DocumentType;
import com.example.potla_vms.client.entity.ReviewStatus;
import com.example.potla_vms.client.repository.ClientContactRepository;
import com.example.potla_vms.client.repository.ClientDocumentRepository;
import com.example.potla_vms.client.repository.ClientRepository;
import com.example.potla_vms.client.service.ClientAccess;
import com.example.potla_vms.client.service.ClientNotifier;
import com.example.potla_vms.client.service.RequiredDocumentPolicy;
import com.example.potla_vms.client.service.impl.ClientServiceImpl;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.support.ClientFixtures;
import com.example.potla_vms.support.TestFixtures;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ClientServiceImplTest {

    @Mock ClientRepository clientRepository;
    @Mock ClientContactRepository contactRepository;
    @Mock ClientDocumentRepository documentRepository;
    @Mock UserRepository userRepository;
    @Mock SessionService sessionService;
    @Mock AuditLogService audit;
    @Mock ClientNotifier notifier;

    private ClientServiceImpl service;
    private Client client;
    private final ClientAccess staff = new ClientAccess(5L, true, 1L, "boss@vms.test");
    private final ClientAccess owner = new ClientAccess(5L, false, 9L, "owner@acme.test");

    @BeforeEach
    void setUp() {
        var props = TestFixtures.props();
        service = new ClientServiceImpl(clientRepository, contactRepository, userRepository, sessionService, audit,
                notifier, new RequiredDocumentPolicy(props, documentRepository), props);
        client = ClientFixtures.client(5, ClientStatus.PENDING);
        when(clientRepository.findById(5L)).thenReturn(Optional.of(client));
        when(clientRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        // all required documents are present unless a test says otherwise
        when(documentRepository.existsByClient_IdAndDocumentTypeAndReviewStatusNot(any(), any(), any())).thenReturn(true);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    // ------------------------------------------------------------ approve / reject

    @Test
    void approvingAPendingClientActivatesItAndNotifiesTheClient() {
        var response = service.approve(5L);
        assertEquals("APPROVED", response.status());
        assertEquals(ClientStatus.APPROVED, client.getStatus());
        assertNotNull(client.getReviewedAt());
        assertNull(client.getStatusReason());
        verify(audit).record("CLIENT", 5L, "APPROVED", "PENDING", "APPROVED", null);
        verify(notifier).inApp(eq(5L), eq("CLIENT_APPROVED"), anyString(), anyString(), eq("/company"));
        verify(notifier).emailPrimaryContact(eq(5L), anyString(), anyString());
    }

    @Test
    void approvalIsRefusedWhileRequiredDocumentsAreMissing() {
        when(documentRepository.existsByClient_IdAndDocumentTypeAndReviewStatusNot(5L, DocumentType.GST_CERTIFICATE, ReviewStatus.REJECTED))
                .thenReturn(false);
        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> service.approve(5L));
        assertEquals("REQUIRED_DOCUMENTS_MISSING", ex.getErrorCode());
        assertTrue(ex.getMessage().contains("gst certificate"));
        assertEquals(ClientStatus.PENDING, client.getStatus());
    }

    @Test
    void onlyPendingClientsCanBeApprovedOrRejected() {
        client.setStatus(ClientStatus.APPROVED);
        assertEquals("INVALID_STATUS_TRANSITION", assertThrows(BusinessRuleException.class, () -> service.approve(5L)).getErrorCode());
        assertEquals("INVALID_STATUS_TRANSITION", assertThrows(BusinessRuleException.class, () -> service.reject(5L, "No reason")).getErrorCode());
    }

    @Test
    void rejectionStoresTheReasonAndTellsTheClientHowToResubmit() {
        var response = service.reject(5L, "  PAN does not match the certificate ");
        assertEquals("REJECTED", response.status());
        assertEquals("PAN does not match the certificate", client.getStatusReason());
        verify(audit).record("CLIENT", 5L, "REJECTED", "PENDING", "REJECTED", "PAN does not match the certificate");
        verify(notifier).inApp(eq(5L), eq("CLIENT_REJECTED"), anyString(),
                org.mockito.ArgumentMatchers.contains("PAN does not match"), eq("/company"));
    }

    // ------------------------------------------------------------ suspend / reactivate

    @Test
    void suspendingSignsOutEveryUserOfTheClient() {
        client.setStatus(ClientStatus.APPROVED);
        User u1 = TestFixtures.user(11, "a@acme.test", TestFixtures.role(4, RoleNames.CLIENT, true), "x");
        User u2 = TestFixtures.user(12, "b@acme.test", TestFixtures.role(4, RoleNames.CLIENT, true), "x");
        when(userRepository.findByClientIdOrderByFullNameAsc(5L)).thenReturn(List.of(u1, u2));

        service.suspend(5L, "Contract dispute");

        assertEquals(ClientStatus.SUSPENDED, client.getStatus());
        assertEquals("Contract dispute", client.getStatusReason());
        verify(sessionService).revokeAllForUser(11L, "CLIENT_SUSPENDED", null);
        verify(sessionService).revokeAllForUser(12L, "CLIENT_SUSPENDED", null);
        verify(audit).record("CLIENT", 5L, "SUSPENDED", "APPROVED", "SUSPENDED", "Contract dispute");
    }

    @Test
    void onlyApprovedClientsCanBeSuspendedAndOnlySuspendedOnesReactivated() {
        assertThrows(BusinessRuleException.class, () -> service.suspend(5L, "Not approved yet"));
        assertThrows(BusinessRuleException.class, () -> service.activate(5L));

        client.setStatus(ClientStatus.SUSPENDED);
        var response = service.activate(5L);
        assertEquals("APPROVED", response.status());
        verify(audit).record("CLIENT", 5L, "REACTIVATED", "SUSPENDED", "APPROVED", null);
    }

    // ------------------------------------------------------------ resubmission

    @Test
    void rejectedClientCanResubmitWhenDocumentsAreComplete() {
        client.setStatus(ClientStatus.REJECTED);
        client.setStatusReason("Fix PAN");
        var response = service.resubmit(owner);
        assertEquals("PENDING", response.status());
        assertNull(client.getStatusReason());
        assertEquals(1, client.getResubmissionCount());
        verify(notifier).staff(eq("CLIENT_RESUBMITTED"), anyString(), anyString(), eq("/clients/5"));
    }

    @Test
    void resubmissionRulesAreEnforced() {
        // wrong status
        assertThrows(BusinessRuleException.class, () -> service.resubmit(owner));
        // staff may not resubmit on behalf of the client
        client.setStatus(ClientStatus.REJECTED);
        assertThrows(ForbiddenOperationException.class, () -> service.resubmit(staff));
        // missing documents
        when(documentRepository.existsByClient_IdAndDocumentTypeAndReviewStatusNot(5L, DocumentType.PAN_CARD, ReviewStatus.REJECTED))
                .thenReturn(false);
        assertEquals("REQUIRED_DOCUMENTS_MISSING", assertThrows(BusinessRuleException.class, () -> service.resubmit(owner)).getErrorCode());
        assertEquals(ClientStatus.REJECTED, client.getStatus());
    }

    // ------------------------------------------------------------ profile

    @Test
    void ownerCanEditEverythingWhilePendingButKycFieldsLockAfterApproval() {
        var changed = ClientFixtures.profile("New Name Ltd", "ABCDE1234F", "29ABCDE1234F1Z5", null);
        service.updateProfile(owner, changed);
        assertEquals("New Name Ltd", client.getCompanyName());

        client.setStatus(ClientStatus.APPROVED);
        var renamed = ClientFixtures.profile("Another Name", "ABCDE1234F", "29ABCDE1234F1Z5", null);
        assertEquals("KYC_FIELDS_LOCKED", assertThrows(BusinessRuleException.class, () -> service.updateProfile(owner, renamed)).getErrorCode());

        // non-KYC changes are fine after approval; staff may change KYC fields
        var website = ClientFixtures.profile("New Name Ltd", "ABCDE1234F", "29ABCDE1234F1Z5", null);
        service.updateProfile(owner, website);
        service.updateProfile(staff, renamed);
        assertEquals("Another Name", client.getCompanyName());
    }

    @Test
    void profileUpdateNormalizesIdentifiersAndRejectsDuplicates() {
        service.updateProfile(staff, ClientFixtures.profile(" Acme ", "abcde1234f", "29abcde1234f1z5", " u12345ka2020ptc123456 "));
        assertEquals("ABCDE1234F", client.getPanNumber());
        assertEquals("29ABCDE1234F1Z5", client.getGstNumber());
        assertEquals("U12345KA2020PTC123456", client.getRegistrationNumber());
        assertEquals("Acme", client.getCompanyName());

        when(clientRepository.existsByGstNumberAndIdNot("27ABCDE1234F1Z5", 5L)).thenReturn(true);
        assertThrows(DuplicateResourceException.class,
                () -> service.updateProfile(staff, ClientFixtures.profile("Acme", "ABCDE1234F", "27ABCDE1234F1Z5", null)));
    }

    @Test
    void atLeastOneIdentifierIsRequired() {
        assertEquals("COMPANY_IDENTIFIER_REQUIRED", assertThrows(BusinessRuleException.class,
                () -> service.updateProfile(staff, ClientFixtures.profile("Acme", null, null, null))).getErrorCode());
    }

    @Test
    void suspendedClientsCannotEditButStaffCan() {
        client.setStatus(ClientStatus.SUSPENDED);
        assertEquals("CLIENT_SUSPENDED", assertThrows(BusinessRuleException.class,
                () -> service.updateProfile(owner, ClientFixtures.profile("Acme Corp", "ABCDE1234F", null, null))).getErrorCode());
        service.updateProfile(staff, ClientFixtures.profile("Acme Corp", "ABCDE1234F", null, null));
    }

    @Test
    void getReportsRequiredAndMissingDocumentsAndResubmitFlag() {
        client.setStatus(ClientStatus.REJECTED);
        when(documentRepository.existsByClient_IdAndDocumentTypeAndReviewStatusNot(5L, DocumentType.GST_CERTIFICATE, ReviewStatus.REJECTED))
                .thenReturn(false);
        var response = service.get(owner);
        assertEquals(List.of("INCORPORATION_CERTIFICATE", "PAN_CARD", "GST_CERTIFICATE"), response.requiredDocuments());
        assertEquals(List.of("GST_CERTIFICATE"), response.missingDocuments());
        assertFalse(response.canResubmit());
    }
}
