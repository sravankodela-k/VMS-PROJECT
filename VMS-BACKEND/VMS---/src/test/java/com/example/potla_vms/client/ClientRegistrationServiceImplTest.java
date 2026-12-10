package com.example.potla_vms.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.repository.RoleRepository;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.client.dto.ClientAdminRequest;
import com.example.potla_vms.client.dto.ClientProfileRequest;
import com.example.potla_vms.client.dto.ClientRegistrationRequest;
import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.entity.ClientContact;
import com.example.potla_vms.client.entity.ClientDocument;
import com.example.potla_vms.client.entity.ClientStatus;
import com.example.potla_vms.client.entity.DocumentType;
import com.example.potla_vms.client.repository.ClientContactRepository;
import com.example.potla_vms.client.repository.ClientDocumentRepository;
import com.example.potla_vms.client.repository.ClientRepository;
import com.example.potla_vms.client.service.ClientNotifier;
import com.example.potla_vms.client.service.RequiredDocumentPolicy;
import com.example.potla_vms.client.service.impl.ClientRegistrationServiceImpl;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.storage.FileStorageService;
import com.example.potla_vms.common.util.ClientInfo;
import com.example.potla_vms.support.ClientFixtures;
import com.example.potla_vms.support.TestFixtures;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ClientRegistrationServiceImplTest {

    private static final ClientInfo CLIENT_INFO = new ClientInfo("127.0.0.1", "JUnit");

    @Mock ClientRepository clientRepository;
    @Mock ClientContactRepository contactRepository;
    @Mock ClientDocumentRepository documentRepository;
    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;
    @Mock FileStorageService storage;
    @Mock AuditLogService audit;
    @Mock ClientNotifier notifier;

    private ClientRegistrationServiceImpl service;

    @BeforeEach
    void setUp() {
        var props = TestFixtures.props();
        service = new ClientRegistrationServiceImpl(clientRepository, contactRepository, documentRepository,
                userRepository, roleRepository, new BCryptPasswordEncoder(4), storage,
                new RequiredDocumentPolicy(props, documentRepository), audit, notifier, props);
        when(roleRepository.findByName(RoleNames.CLIENT)).thenReturn(Optional.of(TestFixtures.role(4, RoleNames.CLIENT, true)));
        when(clientRepository.save(any())).thenAnswer(i -> {
            Client c = i.getArgument(0);
            ReflectionTestUtils.setField(c, "id", 21L);
            return c;
        });
        when(userRepository.save(any())).thenAnswer(i -> {
            User u = i.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 31L);
            return u;
        });
        when(storage.store(any(), anyString(), anyString())).thenReturn("clients/21/stored.pdf");
        when(documentRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    private ClientRegistrationRequest request(String pan, String gst) {
        ClientProfileRequest company = new ClientProfileRequest("Acme Corp", null, pan, gst, "IT", "https://acme.example",
                "1 Main Road", null, "Bengaluru", "Karnataka", "560001", "India", null);
        return new ClientRegistrationRequest(company,
                new ClientAdminRequest("Jane Owner", " Jane@Acme.test ", "+91 98765 43210", "Director", "Str0ng!Pass"));
    }

    private MultipartFile pdf(String name) {
        return new MockMultipartFile("files", name, "application/pdf", ClientFixtures.pdfBytes());
    }

    @Test
    void registersAPendingClientWithAdministratorPrimaryContactAndDocuments() {
        var response = service.register(request("abcde1234f", "29ABCDE1234F1Z5"),
                List.of(pdf("inc.pdf"), pdf("pan.pdf"), pdf("gst.pdf")),
                List.of("INCORPORATION_CERTIFICATE", "PAN_CARD", "GST_CERTIFICATE"), CLIENT_INFO);

        assertEquals(21L, response.clientId());
        assertEquals("PENDING", response.status());

        ArgumentCaptor<Client> client = ArgumentCaptor.forClass(Client.class);
        verify(clientRepository).save(client.capture());
        assertEquals(ClientStatus.PENDING, client.getValue().getStatus());
        assertEquals("ABCDE1234F", client.getValue().getPanNumber());

        ArgumentCaptor<User> user = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(user.capture());
        assertEquals("jane@acme.test", user.getValue().getEmail());
        assertEquals(21L, user.getValue().getClientId());
        assertTrue(user.getValue().isClientAdmin());
        assertEquals(RoleNames.CLIENT, user.getValue().getRole().getName());
        assertTrue(user.getValue().getPasswordHash().startsWith("$2"), "password must be hashed");

        ArgumentCaptor<ClientContact> contact = ArgumentCaptor.forClass(ClientContact.class);
        verify(contactRepository).save(contact.capture());
        assertTrue(contact.getValue().isPrimaryContact());
        assertEquals("jane@acme.test", contact.getValue().getEmail());

        ArgumentCaptor<ClientDocument> docs = ArgumentCaptor.forClass(ClientDocument.class);
        verify(documentRepository, times(3)).save(docs.capture());
        assertEquals(DocumentType.PAN_CARD, docs.getAllValues().get(1).getDocumentType());
        assertEquals(64, docs.getAllValues().get(0).getChecksum().length());

        verify(audit).recordAs(eq(31L), eq("jane@acme.test"), eq("CLIENT"), eq(21L), eq("REGISTERED"), eq(null), eq("PENDING"), eq(null));
        verify(notifier).staff(eq("CLIENT_REGISTERED"), anyString(), anyString(), eq("/clients/21"));
    }

    @Test
    void duplicateEmailIsRejectedBeforeAnythingIsCreated() {
        when(userRepository.existsByEmailIgnoreCase("jane@acme.test")).thenReturn(true);
        DuplicateResourceException ex = assertThrows(DuplicateResourceException.class,
                () -> service.register(request("ABCDE1234F", null), List.of(pdf("a.pdf"), pdf("b.pdf")),
                        List.of("INCORPORATION_CERTIFICATE", "PAN_CARD"), CLIENT_INFO));
        assertEquals("EMAIL_ALREADY_EXISTS", ex.getErrorCode());
        verify(clientRepository, never()).save(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void alreadyRegisteredCompanyIsRejected() {
        when(clientRepository.existsByGstNumber("29ABCDE1234F1Z5")).thenReturn(true);
        assertEquals("CLIENT_ALREADY_REGISTERED", assertThrows(DuplicateResourceException.class,
                () -> service.register(request("ABCDE1234F", "29ABCDE1234F1Z5"),
                        List.of(pdf("a.pdf"), pdf("b.pdf"), pdf("c.pdf")),
                        List.of("INCORPORATION_CERTIFICATE", "PAN_CARD", "GST_CERTIFICATE"), CLIENT_INFO)).getErrorCode());
    }

    @Test
    void applicableRequiredDocumentsMustBeUploaded() {
        // PAN given -> PAN card required in addition to the incorporation certificate
        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.register(request("ABCDE1234F", null), List.of(pdf("a.pdf")),
                        List.of("INCORPORATION_CERTIFICATE"), CLIENT_INFO));
        assertEquals("REQUIRED_DOCUMENTS_MISSING", ex.getErrorCode());
        assertTrue(ex.getMessage().contains("pan card"));
        verify(clientRepository, never()).save(any());

        // no documents at all
        assertEquals("REQUIRED_DOCUMENTS_MISSING", assertThrows(BusinessRuleException.class,
                () -> service.register(request("ABCDE1234F", null), null, null, CLIENT_INFO)).getErrorCode());
    }

    @Test
    void atLeastOneCompanyIdentifierIsRequired() {
        assertEquals("COMPANY_IDENTIFIER_REQUIRED", assertThrows(BusinessRuleException.class,
                () -> service.register(request(null, null), List.of(pdf("a.pdf")),
                        List.of("INCORPORATION_CERTIFICATE"), CLIENT_INFO)).getErrorCode());
    }

    @Test
    void invalidFilesAndTypesAreRejected() {
        MultipartFile text = new MockMultipartFile("files", "notes.txt", "text/plain", "hello".getBytes());
        assertEquals("FILE_TYPE_NOT_ALLOWED", assertThrows(BusinessRuleException.class,
                () -> service.register(request(null, "29ABCDE1234F1Z5"), List.of(text, pdf("g.pdf")),
                        List.of("INCORPORATION_CERTIFICATE", "GST_CERTIFICATE"), CLIENT_INFO)).getErrorCode());
        assertEquals("INVALID_DOCUMENT_TYPE", assertThrows(BusinessRuleException.class,
                () -> service.register(request("ABCDE1234F", null), List.of(pdf("a.pdf")), List.of("PASSPORT"),
                        CLIENT_INFO)).getErrorCode());
        assertEquals("DOCUMENT_TYPE_MISMATCH", assertThrows(BusinessRuleException.class,
                () -> service.register(request("ABCDE1234F", null), List.of(pdf("a.pdf"), pdf("b.pdf")),
                        List.of("INCORPORATION_CERTIFICATE"), CLIENT_INFO)).getErrorCode());
        verify(storage, never()).store(any(), anyString(), anyString());
    }

    @Test
    void storedFilesAreRemovedWhenSavingADocumentFails() {
        when(documentRepository.save(any())).thenThrow(new IllegalStateException("db down"));
        assertThrows(IllegalStateException.class, () -> service.register(request("ABCDE1234F", null),
                List.of(pdf("a.pdf"), pdf("b.pdf")), List.of("INCORPORATION_CERTIFICATE", "PAN_CARD"), CLIENT_INFO));
        verify(storage).delete("clients/21/stored.pdf");
    }

    @Test
    void registrationConfigDescribesTheRules() {
        var config = service.config();
        assertEquals(List.of("INCORPORATION_CERTIFICATE"), config.requiredDocuments());
        assertEquals("PAN_CARD", config.conditionalDocuments().get("panNumber"));
        assertEquals("GST_CERTIFICATE", config.conditionalDocuments().get("gstNumber"));
        assertEquals(5, config.maxFileSizeMb());
        assertTrue(config.allowedExtensions().contains("pdf"));
    }
}
