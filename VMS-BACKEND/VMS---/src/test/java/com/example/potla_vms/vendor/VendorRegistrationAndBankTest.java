package com.example.potla_vms.vendor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.security.AesGcmEncryptionService;
import com.example.potla_vms.common.security.DataEncryptionService;
import com.example.potla_vms.common.storage.FileStorageService;
import com.example.potla_vms.common.util.ClientInfo;
import com.example.potla_vms.support.ClientFixtures;
import com.example.potla_vms.support.TestFixtures;
import com.example.potla_vms.support.VendorFixtures;
import com.example.potla_vms.vendor.dto.BankDetailsRequest;
import com.example.potla_vms.vendor.dto.VendorAdminRequest;
import com.example.potla_vms.vendor.dto.VendorRegistrationRequest;
import com.example.potla_vms.vendor.entity.BankAccountType;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorBankDetails;
import com.example.potla_vms.vendor.entity.VendorDocument;
import com.example.potla_vms.vendor.entity.VendorDocumentType;
import com.example.potla_vms.vendor.entity.VendorStatus;
import com.example.potla_vms.vendor.entity.VendorUser;
import com.example.potla_vms.vendor.repository.VendorBankDetailsRepository;
import com.example.potla_vms.vendor.repository.VendorDocumentRepository;
import com.example.potla_vms.vendor.repository.VendorRepository;
import com.example.potla_vms.vendor.repository.VendorUserRepository;
import com.example.potla_vms.vendor.service.RequiredVendorDocumentPolicy;
import com.example.potla_vms.vendor.service.VendorAccess;
import com.example.potla_vms.vendor.service.VendorNotifier;
import com.example.potla_vms.vendor.service.impl.VendorBankServiceImpl;
import com.example.potla_vms.vendor.service.impl.VendorRegistrationServiceImpl;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VendorRegistrationAndBankTest {

    private static final ClientInfo CLIENT_INFO = new ClientInfo("127.0.0.1", "JUnit");

    @Mock VendorRepository vendorRepository;
    @Mock VendorDocumentRepository documentRepository;
    @Mock VendorUserRepository vendorUserRepository;
    @Mock VendorBankDetailsRepository bankRepository;
    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;
    @Mock FileStorageService storage;
    @Mock AuditLogService audit;
    @Mock VendorNotifier notifier;

    private final DataEncryptionService encryption = new AesGcmEncryptionService(new byte[32]);
    private VendorBankServiceImpl bankService;
    private VendorRegistrationServiceImpl registration;

    @BeforeEach
    void setUp() {
        var settings = VendorFixtures.settings();
        bankService = new VendorBankServiceImpl(vendorRepository, bankRepository, encryption, audit, notifier);
        registration = new VendorRegistrationServiceImpl(vendorRepository, documentRepository, vendorUserRepository,
                userRepository, roleRepository, new BCryptPasswordEncoder(4), storage,
                new RequiredVendorDocumentPolicy(settings, documentRepository, bankRepository), bankService, audit,
                notifier, TestFixtures.props(), settings);
        when(roleRepository.findByName(RoleNames.VENDOR)).thenReturn(Optional.of(TestFixtures.role(3, RoleNames.VENDOR, true)));
        when(vendorRepository.save(any())).thenAnswer(i -> {
            Vendor v = i.getArgument(0);
            ReflectionTestUtils.setField(v, "id", 21L);
            return v;
        });
        when(userRepository.save(any())).thenAnswer(i -> {
            User u = i.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 31L);
            return u;
        });
        when(vendorUserRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(bankRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(documentRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(storage.store(any(), anyString(), anyString())).thenReturn("vendors/21/stored.pdf");
    }

    private MultipartFile pdf(String name) {
        return new MockMultipartFile("files", name, "application/pdf", ClientFixtures.pdfBytes());
    }

    private BankDetailsRequest bank(String number) {
        return new BankDetailsRequest("Talent Bridge Staffing", "HDFC Bank", "MG Road", number, "hdfc0001234", BankAccountType.CURRENT);
    }

    private VendorRegistrationRequest request(String pan, String gst, BankDetailsRequest bank) {
        return new VendorRegistrationRequest(VendorFixtures.profile("Talent Bridge Staffing", pan, gst, null),
                new VendorAdminRequest("Vik Vendor", " Vik@TalentBridge.test ", "+91 98765 43210", "Str0ng!Pass"), bank);
    }

    // ------------------------------------------------------------ registration

    @Test
    void registersAPendingVendorWithAnAdministratorAccountAndDocuments() {
        var response = registration.register(request("abcde1234f", "29ABCDE1234F1Z5", null),
                List.of(pdf("agreement.pdf"), pdf("pan.pdf"), pdf("gst.pdf")),
                List.of("AGREEMENT", "PAN_CARD", "GST_CERTIFICATE"), CLIENT_INFO);

        assertEquals(21L, response.vendorId());
        assertEquals("PENDING", response.status());

        ArgumentCaptor<Vendor> vendor = ArgumentCaptor.forClass(Vendor.class);
        verify(vendorRepository).save(vendor.capture());
        assertEquals(VendorStatus.PENDING, vendor.getValue().getStatus());
        assertEquals("ABCDE1234F", vendor.getValue().getPanNumber());
        assertEquals("vik@talentbridge.test", vendor.getValue().getContactEmail());

        ArgumentCaptor<User> user = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(user.capture());
        assertEquals("vik@talentbridge.test", user.getValue().getEmail());
        assertEquals(RoleNames.VENDOR, user.getValue().getRole().getName());
        assertTrue(user.getValue().getPasswordHash().startsWith("$2"));

        ArgumentCaptor<VendorUser> mapping = ArgumentCaptor.forClass(VendorUser.class);
        verify(vendorUserRepository).save(mapping.capture());
        assertTrue(mapping.getValue().isVendorAdmin());
        assertEquals(31L, mapping.getValue().getUser().getId());

        ArgumentCaptor<VendorDocument> docs = ArgumentCaptor.forClass(VendorDocument.class);
        verify(documentRepository, times(3)).save(docs.capture());
        assertEquals(VendorDocumentType.PAN_CARD, docs.getAllValues().get(1).getDocumentType());
        verify(bankRepository, never()).save(any());
        verify(notifier).staff(eq("VENDOR_REGISTERED"), anyString(), anyString(), eq("/vendors/21"));
        verify(audit).recordAs(eq(31L), eq("vik@talentbridge.test"), eq("VENDOR"), eq(21L), eq("REGISTERED"), eq(null), eq("PENDING"), eq(null));
    }

    @Test
    void bankDetailsAtRegistrationAreEncryptedAndNeedABankProof() {
        BusinessRuleException missing = assertThrows(BusinessRuleException.class, () -> registration.register(
                request("ABCDE1234F", null, bank("123456789012")), List.of(pdf("a.pdf"), pdf("p.pdf")),
                List.of("AGREEMENT", "PAN_CARD"), CLIENT_INFO));
        assertTrue(missing.getMessage().contains("bank proof"));

        registration.register(request("ABCDE1234F", null, bank("123456789012")),
                List.of(pdf("a.pdf"), pdf("p.pdf"), pdf("b.pdf")), List.of("AGREEMENT", "PAN_CARD", "BANK_PROOF"), CLIENT_INFO);
        ArgumentCaptor<VendorBankDetails> saved = ArgumentCaptor.forClass(VendorBankDetails.class);
        verify(bankRepository).save(saved.capture());
        assertEquals("9012", saved.getValue().getAccountLast4());
        assertEquals("HDFC0001234", saved.getValue().getIfscCode());
        assertFalse(saved.getValue().getAccountNumberEncrypted().contains("123456789012"));
        assertEquals("123456789012", encryption.decrypt(saved.getValue().getAccountNumberEncrypted()));
    }

    @Test
    void duplicateEmailAndAlreadyRegisteredAgenciesAreRejected() {
        when(userRepository.existsByEmailIgnoreCase("vik@talentbridge.test")).thenReturn(true);
        assertEquals("EMAIL_ALREADY_EXISTS", assertThrows(DuplicateResourceException.class, () -> registration.register(
                request("ABCDE1234F", null, null), List.of(pdf("a.pdf"), pdf("p.pdf")), List.of("AGREEMENT", "PAN_CARD"), CLIENT_INFO)).getErrorCode());
        verify(vendorRepository, never()).save(any());

        when(userRepository.existsByEmailIgnoreCase("vik@talentbridge.test")).thenReturn(false);
        when(vendorRepository.existsByGstNumber("29ABCDE1234F1Z5")).thenReturn(true);
        assertEquals("VENDOR_ALREADY_REGISTERED", assertThrows(DuplicateResourceException.class, () -> registration.register(
                request("ABCDE1234F", "29ABCDE1234F1Z5", null), List.of(pdf("a.pdf"), pdf("p.pdf"), pdf("g.pdf")),
                List.of("AGREEMENT", "PAN_CARD", "GST_CERTIFICATE"), CLIENT_INFO)).getErrorCode());
    }

    @Test
    void agreementAndApplicableDocumentsAreRequired() {
        // the signed agreement is always required
        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> registration.register(
                request("ABCDE1234F", null, null), List.of(pdf("p.pdf")), List.of("PAN_CARD"), CLIENT_INFO));
        assertEquals("REQUIRED_DOCUMENTS_MISSING", ex.getErrorCode());
        assertTrue(ex.getMessage().contains("agreement"));
        assertEquals("REQUIRED_DOCUMENTS_MISSING", assertThrows(BusinessRuleException.class,
                () -> registration.register(request("ABCDE1234F", null, null), null, null, CLIENT_INFO)).getErrorCode());
        assertEquals("COMPANY_IDENTIFIER_REQUIRED", assertThrows(BusinessRuleException.class, () -> registration.register(
                request(null, null, null), List.of(pdf("a.pdf")), List.of("AGREEMENT"), CLIENT_INFO)).getErrorCode());
    }

    @Test
    void invalidFilesAndTypesAreRefusedAndStoredFilesAreCleanedUp() {
        MultipartFile exe = new MockMultipartFile("files", "agreement.pdf", "application/pdf", "MZ-not-a-pdf".getBytes());
        assertEquals("FILE_CONTENT_MISMATCH", assertThrows(BusinessRuleException.class, () -> registration.register(
                request(null, "29ABCDE1234F1Z5", null), List.of(exe, pdf("g.pdf")), List.of("AGREEMENT", "GST_CERTIFICATE"), CLIENT_INFO)).getErrorCode());
        assertEquals("INVALID_DOCUMENT_TYPE", assertThrows(BusinessRuleException.class, () -> registration.register(
                request("ABCDE1234F", null, null), List.of(pdf("a.pdf")), List.of("PASSPORT"), CLIENT_INFO)).getErrorCode());
        assertEquals("DOCUMENT_TYPE_MISMATCH", assertThrows(BusinessRuleException.class, () -> registration.register(
                request("ABCDE1234F", null, null), List.of(pdf("a.pdf"), pdf("b.pdf")), List.of("AGREEMENT"), CLIENT_INFO)).getErrorCode());
        verify(storage, never()).store(any(), anyString(), anyString());

        when(documentRepository.save(any())).thenThrow(new IllegalStateException("db down"));
        assertThrows(IllegalStateException.class, () -> registration.register(request("ABCDE1234F", null, null),
                List.of(pdf("a.pdf"), pdf("p.pdf")), List.of("AGREEMENT", "PAN_CARD"), CLIENT_INFO));
        verify(storage).delete("vendors/21/stored.pdf");
    }

    @Test
    void registrationConfigDescribesTheRules() {
        var config = registration.config();
        assertEquals(List.of("AGREEMENT"), config.requiredDocuments());
        assertEquals("BANK_PROOF", config.conditionalDocuments().get("bank"));
        assertEquals("PAN_CARD", config.conditionalDocuments().get("panNumber"));
        assertEquals(5, config.maxFileSizeMb());
    }

    // ------------------------------------------------------------ bank details

    private final VendorAccess owner = new VendorAccess(5L, false, 9L, "owner@tb.test", true);
    private final VendorAccess staff = new VendorAccess(5L, true, 1L, "boss@vms.test", false);

    @Test
    void bankDetailsAreEncryptedMaskedAndNeverAuditedInClearText() {
        Vendor vendor = VendorFixtures.vendor(5, VendorStatus.PENDING);
        when(vendorRepository.findById(5L)).thenReturn(Optional.of(vendor));
        when(bankRepository.findByVendor_Id(5L)).thenReturn(Optional.empty());

        var response = bankService.save(owner, bank("123456789012"));
        assertEquals("XXXXXXXX9012", response.accountNumberMasked());
        assertTrue(response.configured());

        ArgumentCaptor<VendorBankDetails> saved = ArgumentCaptor.forClass(VendorBankDetails.class);
        verify(bankRepository).save(saved.capture());
        assertEquals("123456789012", encryption.decrypt(saved.getValue().getAccountNumberEncrypted()));
        ArgumentCaptor<String> auditReason = ArgumentCaptor.forClass(String.class);
        verify(audit).record(eq("VENDOR"), eq(5L), eq("BANK_DETAILS_UPDATED"), eq(null), eq(null), auditReason.capture());
        assertFalse(auditReason.getValue().contains("1234"));
    }

    @Test
    void firstSaveNeedsAnAccountNumberButLaterEditsMayKeepTheStoredOne() {
        Vendor vendor = VendorFixtures.vendor(5, VendorStatus.PENDING);
        when(vendorRepository.findById(5L)).thenReturn(Optional.of(vendor));
        when(bankRepository.findByVendor_Id(5L)).thenReturn(Optional.empty());
        assertEquals("ACCOUNT_NUMBER_REQUIRED", assertThrows(BusinessRuleException.class, () -> bankService.save(owner, bank(""))).getErrorCode());

        VendorBankDetails existing = new VendorBankDetails();
        existing.setVendor(vendor);
        existing.setAccountNumberEncrypted(encryption.encrypt("123456789012"));
        existing.setAccountLast4("9012");
        when(bankRepository.findByVendor_Id(5L)).thenReturn(Optional.of(existing));
        String before = existing.getAccountNumberEncrypted();
        var response = bankService.save(owner, new BankDetailsRequest("Talent Bridge", "ICICI Bank", null, "", "icic0000001", BankAccountType.SAVINGS));
        assertEquals(before, existing.getAccountNumberEncrypted());
        assertEquals("ICICI Bank", response.bankName());
        assertEquals("ICIC0000001", response.ifscCode());

        bankService.save(owner, bank("999988887777"));
        assertNotEquals(before, existing.getAccountNumberEncrypted());
        assertEquals("7777", existing.getAccountLast4());
    }

    @Test
    void changesByAnApprovedVendorAlertStaffAndSuspendedVendorsCannotEdit() {
        Vendor vendor = VendorFixtures.vendor(5, VendorStatus.APPROVED);
        when(vendorRepository.findById(5L)).thenReturn(Optional.of(vendor));
        when(bankRepository.existsByVendor_Id(5L)).thenReturn(true);
        VendorBankDetails existing = new VendorBankDetails();
        existing.setAccountNumberEncrypted(encryption.encrypt("123456789012"));
        existing.setAccountLast4("9012");
        when(bankRepository.findByVendor_Id(5L)).thenReturn(Optional.of(existing));

        bankService.save(owner, bank("111122223333"));
        verify(notifier).staff(eq("VENDOR_BANK_CHANGED"), anyString(), anyString(), eq("/vendors/5"));

        bankService.save(staff, bank("222233334444"));
        verify(notifier, times(1)).staff(eq("VENDOR_BANK_CHANGED"), anyString(), anyString(), anyString()); // staff edits do not alert

        vendor.setStatus(VendorStatus.SUSPENDED);
        assertEquals("VENDOR_NOT_ACTIVE", assertThrows(BusinessRuleException.class, () -> bankService.save(owner, bank("333344445555"))).getErrorCode());
    }

    @Test
    void revealReturnsTheFullNumberAndIsAudited() {
        Vendor vendor = VendorFixtures.vendor(5, VendorStatus.APPROVED);
        when(vendorRepository.findById(5L)).thenReturn(Optional.of(vendor));
        VendorBankDetails existing = new VendorBankDetails();
        existing.setAccountHolderName("Talent Bridge");
        existing.setBankName("HDFC Bank");
        existing.setIfscCode("HDFC0001234");
        existing.setAccountType(BankAccountType.CURRENT);
        existing.setAccountNumberEncrypted(encryption.encrypt("123456789012"));
        existing.setAccountLast4("9012");
        when(bankRepository.findByVendor_Id(5L)).thenReturn(Optional.of(existing));

        assertEquals("123456789012", bankService.reveal(5L).accountNumber());
        verify(audit).record("VENDOR", 5L, "BANK_DETAILS_REVEALED", null, null, "Full account number viewed");

        when(bankRepository.findByVendor_Id(5L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> bankService.reveal(5L));
    }

    @Test
    void getReturnsMaskedDataOrAnUnconfiguredMarker() {
        Vendor vendor = VendorFixtures.vendor(5, VendorStatus.APPROVED);
        when(vendorRepository.findById(5L)).thenReturn(Optional.of(vendor));
        when(bankRepository.findByVendor_Id(5L)).thenReturn(Optional.empty());
        assertFalse(bankService.get(staff).configured());

        VendorBankDetails existing = new VendorBankDetails();
        existing.setAccountHolderName("TB");
        existing.setBankName("HDFC");
        existing.setIfscCode("HDFC0001234");
        existing.setAccountType(BankAccountType.SAVINGS);
        existing.setAccountNumberEncrypted(encryption.encrypt("123456789012"));
        existing.setAccountLast4("9012");
        when(bankRepository.findByVendor_Id(5L)).thenReturn(Optional.of(existing));
        var masked = bankService.get(staff);
        assertEquals("XXXXXXXX9012", masked.accountNumberMasked());
        assertFalse(masked.toString().contains("123456789012"));
    }
}
