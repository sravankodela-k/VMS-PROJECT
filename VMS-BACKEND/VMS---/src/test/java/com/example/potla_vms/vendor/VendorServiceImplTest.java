package com.example.potla_vms.vendor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.service.SessionService;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.support.TestFixtures;
import com.example.potla_vms.support.VendorFixtures;
import com.example.potla_vms.vendor.entity.DocumentReviewStatus;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorDocumentType;
import com.example.potla_vms.vendor.entity.VendorStatus;
import com.example.potla_vms.vendor.entity.VendorTier;
import com.example.potla_vms.vendor.entity.VendorUser;
import com.example.potla_vms.vendor.repository.VendorBankDetailsRepository;
import com.example.potla_vms.vendor.repository.VendorDocumentRepository;
import com.example.potla_vms.vendor.repository.VendorRepository;
import com.example.potla_vms.vendor.repository.VendorUserRepository;
import com.example.potla_vms.vendor.service.RequiredVendorDocumentPolicy;
import com.example.potla_vms.vendor.service.VendorAccess;
import com.example.potla_vms.vendor.service.VendorNotifier;
import com.example.potla_vms.vendor.service.impl.VendorServiceImpl;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class VendorServiceImplTest {

    @Mock VendorRepository vendorRepository;
    @Mock VendorUserRepository vendorUserRepository;
    @Mock VendorDocumentRepository documentRepository;
    @Mock VendorBankDetailsRepository bankRepository;
    @Mock SessionService sessionService;
    @Mock AuditLogService audit;
    @Mock VendorNotifier notifier;

    private VendorServiceImpl service;
    private Vendor vendor;
    private final VendorAccess staff = new VendorAccess(5L, true, 1L, "boss@vms.test", false);
    private final VendorAccess owner = new VendorAccess(5L, false, 9L, "owner@tb.test", true);

    @BeforeEach
    void setUp() {
        var settings = VendorFixtures.settings();
        service = new VendorServiceImpl(vendorRepository, vendorUserRepository, sessionService, audit, notifier,
                new RequiredVendorDocumentPolicy(settings, documentRepository, bankRepository), settings);
        vendor = VendorFixtures.vendor(5, VendorStatus.PENDING);
        when(vendorRepository.findById(5L)).thenReturn(Optional.of(vendor));
        when(vendorRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        // every required document is present unless a test says otherwise
        when(documentRepository.existsByVendor_IdAndDocumentTypeAndReviewStatusNot(any(), any(), any())).thenReturn(true);
    }

    // ------------------------------------------------------------ approval and tiers

    @Test
    void approvalActivatesTheVendorAndAssignsTheEmpanelmentTier() {
        var response = service.approve(5L, VendorTier.GOLD);
        assertEquals("APPROVED", response.status());
        assertEquals("GOLD", response.tier());
        assertEquals(VendorStatus.APPROVED, vendor.getStatus());
        assertNotNull(vendor.getTierChangedAt());
        verify(audit).record("VENDOR", 5L, "APPROVED", "PENDING", "APPROVED", null);
        verify(audit).record(eq("VENDOR"), eq(5L), eq("TIER_ASSIGNED"), eq(null), eq("GOLD"), anyString());
        verify(notifier).inApp(eq(5L), eq("VENDOR_APPROVED"), anyString(), anyString(), eq("/agency"));
        verify(notifier).emailContact(eq(vendor), anyString(), anyString());
    }

    @Test
    void approvalNeedsTheApplicableDocuments() {
        // PAN and GSTIN given -> the agreement, PAN card and GST certificate are required; GST certificate is missing
        when(documentRepository.existsByVendor_IdAndDocumentTypeAndReviewStatusNot(5L, VendorDocumentType.GST_CERTIFICATE, DocumentReviewStatus.REJECTED))
                .thenReturn(false);
        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> service.approve(5L, VendorTier.BRONZE));
        assertEquals("REQUIRED_DOCUMENTS_MISSING", ex.getErrorCode());
        assertTrue(ex.getMessage().contains("gst certificate"));
        assertEquals(VendorStatus.PENDING, vendor.getStatus());
        assertNull(vendor.getTier());
    }

    @Test
    void bankProofIsRequiredOnceBankDetailsAreOnFile() {
        when(bankRepository.existsByVendor_Id(5L)).thenReturn(true);
        when(documentRepository.existsByVendor_IdAndDocumentTypeAndReviewStatusNot(5L, VendorDocumentType.BANK_PROOF, DocumentReviewStatus.REJECTED))
                .thenReturn(false);
        assertTrue(assertThrows(BusinessRuleException.class, () -> service.approve(5L, VendorTier.SILVER)).getMessage().contains("bank proof"));
        assertEquals(List.of("AGREEMENT", "PAN_CARD", "GST_CERTIFICATE", "BANK_PROOF"), service.get(owner).requiredDocuments());
    }

    @Test
    void onlyPendingVendorsCanBeApprovedOrRejected() {
        vendor.setStatus(VendorStatus.APPROVED);
        assertEquals("INVALID_STATUS_TRANSITION", assertThrows(BusinessRuleException.class, () -> service.approve(5L, VendorTier.GOLD)).getErrorCode());
        assertEquals("INVALID_STATUS_TRANSITION", assertThrows(BusinessRuleException.class, () -> service.reject(5L, "Not valid")).getErrorCode());
    }

    @Test
    void rejectionStoresTheReasonAndTellsTheVendorHowToResubmit() {
        var response = service.reject(5L, "  GST certificate is expired ");
        assertEquals("REJECTED", response.status());
        assertEquals("GST certificate is expired", vendor.getStatusReason());
        verify(notifier).inApp(eq(5L), eq("VENDOR_REJECTED"), anyString(),
                org.mockito.ArgumentMatchers.contains("GST certificate is expired"), eq("/agency"));
    }

    @Test
    void tierCanBeChangedForApprovedVendorsWithAReasonAndHistory() {
        vendor.setStatus(VendorStatus.APPROVED);
        vendor.setTier(VendorTier.BRONZE);
        var response = service.changeTier(5L, VendorTier.GOLD, "Excellent offer-to-join ratio");
        assertEquals("GOLD", response.tier());
        verify(audit).record("VENDOR", 5L, "TIER_CHANGED", "BRONZE", "GOLD", "Excellent offer-to-join ratio");

        assertEquals("TIER_UNCHANGED", assertThrows(BusinessRuleException.class,
                () -> service.changeTier(5L, VendorTier.GOLD, "Same again")).getErrorCode());
        vendor.setStatus(VendorStatus.PENDING);
        assertEquals("INVALID_STATUS_TRANSITION", assertThrows(BusinessRuleException.class,
                () -> service.changeTier(5L, VendorTier.SILVER, "Not approved yet")).getErrorCode());
    }

    // ------------------------------------------------------------ suspension and blacklist

    private VendorUser member(long userId) {
        User u = TestFixtures.user(userId, "u" + userId + "@tb.test", TestFixtures.role(3, RoleNames.VENDOR, true), "x");
        VendorUser vu = new VendorUser();
        ReflectionTestUtils.setField(vu, "id", userId);
        vu.setUser(u);
        vu.setVendor(vendor);
        return vu;
    }

    @Test
    void suspendingSignsOutEveryAgencyUser() {
        vendor.setStatus(VendorStatus.APPROVED);
        when(vendorUserRepository.findByVendor_IdOrderByUser_FullNameAsc(5L)).thenReturn(List.of(member(11), member(12)));
        service.suspend(5L, "Quality concerns");
        assertEquals(VendorStatus.SUSPENDED, vendor.getStatus());
        verify(sessionService).revokeAllForUser(11L, "VENDOR_SUSPENDED", null);
        verify(sessionService).revokeAllForUser(12L, "VENDOR_SUSPENDED", null);
        verify(audit).record("VENDOR", 5L, "SUSPENDED", "APPROVED", "SUSPENDED", "Quality concerns");
    }

    @Test
    void suspendAndReactivateFollowTheStatusRules() {
        assertThrows(BusinessRuleException.class, () -> service.suspend(5L, "Not approved"));
        assertThrows(BusinessRuleException.class, () -> service.activate(5L));
        vendor.setStatus(VendorStatus.SUSPENDED);
        assertEquals("APPROVED", service.activate(5L).status());
        verify(audit).record("VENDOR", 5L, "REACTIVATED", "SUSPENDED", "APPROVED", null);
    }

    @Test
    void blacklistingBlocksTheVendorAndLiftingItLeavesItSuspended() {
        vendor.setStatus(VendorStatus.APPROVED);
        when(vendorUserRepository.findByVendor_IdOrderByUser_FullNameAsc(5L)).thenReturn(List.of(member(11)));
        assertEquals("BLACKLISTED", service.blacklist(5L, "Submitted forged profiles").status());
        verify(sessionService).revokeAllForUser(11L, "VENDOR_BLACKLISTED", null);
        verify(audit).record("VENDOR", 5L, "BLACKLISTED", "APPROVED", "BLACKLISTED", "Submitted forged profiles");

        assertEquals("INVALID_STATUS_TRANSITION", assertThrows(BusinessRuleException.class, () -> service.blacklist(5L, "Again")).getErrorCode());
        assertThrows(BusinessRuleException.class, () -> service.activate(5L)); // blacklisted vendors cannot simply be reactivated

        assertEquals("SUSPENDED", service.liftBlacklist(5L, "Appeal accepted after audit").status());
        verify(audit).record("VENDOR", 5L, "BLACKLIST_LIFTED", "BLACKLISTED", "SUSPENDED", "Appeal accepted after audit");
        assertThrows(BusinessRuleException.class, () -> service.liftBlacklist(5L, "Not blacklisted"));
    }

    @Test
    void pendingVendorsCanAlsoBeBlacklisted() {
        assertEquals("BLACKLISTED", service.blacklist(5L, "Fraudulent registration").status());
    }

    // ------------------------------------------------------------ rule 4 and directory

    @Test
    void onlyApprovedVendorsAreActiveForAllocation() {
        when(vendorRepository.existsByIdAndStatus(5L, VendorStatus.APPROVED)).thenReturn(true);
        assertTrue(service.isApprovedAndActive(5L));
        assertFalse(service.isApprovedAndActive(6L));
        assertFalse(service.isApprovedAndActive(null));
    }

    // ------------------------------------------------------------ resubmission and profile

    @Test
    void rejectedVendorResubmitsOnlyThroughItsOwnAdministrator() {
        vendor.setStatus(VendorStatus.REJECTED);
        assertThrows(ForbiddenOperationException.class, () -> service.resubmit(staff));
        assertEquals("PENDING", service.resubmit(owner).status());
        assertEquals(1, vendor.getResubmissionCount());
        verify(notifier).staff(eq("VENDOR_RESUBMITTED"), anyString(), anyString(), eq("/vendors/5"));

        vendor.setStatus(VendorStatus.APPROVED);
        assertThrows(BusinessRuleException.class, () -> service.resubmit(owner));
    }

    @Test
    void resubmissionNeedsTheRequiredDocuments() {
        vendor.setStatus(VendorStatus.REJECTED);
        when(documentRepository.existsByVendor_IdAndDocumentTypeAndReviewStatusNot(5L, VendorDocumentType.AGREEMENT, DocumentReviewStatus.REJECTED))
                .thenReturn(false);
        assertEquals("REQUIRED_DOCUMENTS_MISSING", assertThrows(BusinessRuleException.class, () -> service.resubmit(owner)).getErrorCode());
    }

    @Test
    void kycFieldsLockAfterApprovalForTheVendorButNotForStaff() {
        vendor.setStatus(VendorStatus.APPROVED);
        var renamed = VendorFixtures.profile("Another Name", "ABCDE1234F", "29ABCDE1234F1Z5", null);
        assertEquals("KYC_FIELDS_LOCKED", assertThrows(BusinessRuleException.class, () -> service.updateProfile(owner, renamed)).getErrorCode());
        service.updateProfile(staff, renamed);
        assertEquals("Another Name", vendor.getAgencyName());
        // contact and address changes stay allowed for the vendor
        var contact = VendorFixtures.profile("Another Name", "ABCDE1234F", "29ABCDE1234F1Z5", null);
        service.updateProfile(owner, contact);
    }

    @Test
    void profileUpdateNormalizesIdentifiersAndRejectsDuplicates() {
        service.updateProfile(staff, VendorFixtures.profile(" Talent Bridge ", "abcde1234f", "29abcde1234f1z5", " u12345ka2020ptc123456 "));
        assertEquals("ABCDE1234F", vendor.getPanNumber());
        assertEquals("29ABCDE1234F1Z5", vendor.getGstNumber());
        assertEquals("U12345KA2020PTC123456", vendor.getRegistrationNumber());
        assertEquals("Talent Bridge", vendor.getAgencyName());

        when(vendorRepository.existsByGstNumberAndIdNot("27ABCDE1234F1Z5", 5L)).thenReturn(true);
        assertThrows(DuplicateResourceException.class,
                () -> service.updateProfile(staff, VendorFixtures.profile("TB", "ABCDE1234F", "27ABCDE1234F1Z5", null)));
        assertEquals("COMPANY_IDENTIFIER_REQUIRED", assertThrows(BusinessRuleException.class,
                () -> service.updateProfile(staff, VendorFixtures.profile("TB", null, null, null))).getErrorCode());
    }

    @Test
    void suspendedOrBlacklistedVendorsCannotEditButStaffCan() {
        for (VendorStatus blocked : List.of(VendorStatus.SUSPENDED, VendorStatus.BLACKLISTED)) {
            vendor.setStatus(blocked);
            assertEquals("VENDOR_NOT_ACTIVE", assertThrows(BusinessRuleException.class,
                    () -> service.updateProfile(owner, VendorFixtures.profile("Talent Bridge Staffing", "ABCDE1234F", null, null))).getErrorCode());
            service.updateProfile(staff, VendorFixtures.profile("Talent Bridge Staffing", "ABCDE1234F", null, null));
        }
    }

    @Test
    void getFlagsTheCallerAsAgencyAdministratorOnlyForOwnerAccess() {
        assertTrue(service.get(owner).vendorAdmin());
        assertFalse(service.get(staff).vendorAdmin());
    }
}
