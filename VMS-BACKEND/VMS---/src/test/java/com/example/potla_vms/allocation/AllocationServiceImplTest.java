package com.example.potla_vms.allocation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.potla_vms.allocation.dto.AllocateRequest;
import com.example.potla_vms.allocation.dto.AllocationDeclineRequest;
import com.example.potla_vms.allocation.dto.AllocationResponse;
import com.example.potla_vms.allocation.dto.AllocationRevokeRequest;
import com.example.potla_vms.allocation.dto.AllocationTermsRequest;
import com.example.potla_vms.allocation.dto.ReallocateRequest;
import com.example.potla_vms.allocation.dto.VendorSuggestionResponse;
import com.example.potla_vms.allocation.entity.Allocation;
import com.example.potla_vms.allocation.entity.AllocationHistory;
import com.example.potla_vms.allocation.entity.AllocationRule;
import com.example.potla_vms.allocation.entity.AllocationStatus;
import com.example.potla_vms.allocation.entity.ReallocationPolicy;
import com.example.potla_vms.allocation.repository.AllocationHistoryRepository;
import com.example.potla_vms.allocation.repository.AllocationRepository;
import com.example.potla_vms.allocation.service.AllocationAccess;
import com.example.potla_vms.allocation.service.AllocationNotifier;
import com.example.potla_vms.allocation.service.AllocationRuleService;
import com.example.potla_vms.allocation.service.VendorMatchingService;
import com.example.potla_vms.allocation.service.impl.AllocationServiceImpl;
import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.entity.ClientStatus;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.ApiException;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.requirement.entity.Requirement;
import com.example.potla_vms.requirement.entity.RequirementStatus;
import com.example.potla_vms.requirement.repository.RequirementRepository;
import com.example.potla_vms.support.AllocationFixtures;
import com.example.potla_vms.support.ClientFixtures;
import com.example.potla_vms.support.TestFixtures;
import com.example.potla_vms.support.VendorFixtures;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorStatus;
import com.example.potla_vms.vendor.repository.VendorRepository;
import com.example.potla_vms.vendor.repository.VendorUserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AllocationServiceImplTest {

    @Mock AllocationRepository allocationRepository;
    @Mock AllocationHistoryRepository historyRepository;
    @Mock RequirementRepository requirementRepository;
    @Mock VendorRepository vendorRepository;
    @Mock AllocationRuleService rules;
    @Mock VendorMatchingService matching;
    @Mock AllocationNotifier notifier;
    @Mock AuditLogService audit;
    @Mock UserRepository userRepository;
    @Mock VendorUserRepository vendorUserRepository;

    private AllocationServiceImpl service;
    private AllocationRule rule;

    private Client client;
    private Requirement requirement;
    private Vendor vendor201;
    private Vendor vendor203;
    private Vendor suspended;
    private Vendor otherAgency;
    private User admin;
    private User vendorUser;
    private final List<Allocation> saved = new ArrayList<>();
    private final List<AllocationHistory> savedHistory = new ArrayList<>();
    private final AtomicLong idSeq = new AtomicLong(900);

    @BeforeEach
    void setUp() {
        service = new AllocationServiceImpl(allocationRepository, historyRepository, requirementRepository,
                vendorRepository, rules, matching, notifier, audit,
                new AllocationAccess(userRepository, vendorUserRepository), AllocationFixtures.settings());

        client = ClientFixtures.client(5L, ClientStatus.APPROVED);
        requirement = AllocationFixtures.requirement(500L, client, RequirementStatus.OPEN);
        vendor201 = VendorFixtures.vendor(201L, VendorStatus.APPROVED);
        vendor203 = VendorFixtures.vendor(203L, VendorStatus.APPROVED);
        suspended = VendorFixtures.vendor(202L, VendorStatus.SUSPENDED);
        otherAgency = VendorFixtures.vendor(204L, VendorStatus.APPROVED);
        admin = TestFixtures.user(2L, "admin@vms.test", TestFixtures.role(2, RoleNames.ADMIN, true), "x");
        vendorUser = TestFixtures.user(30L, "vik@talentbridge.test", TestFixtures.role(3, RoleNames.VENDOR, true), "x");

        rule = AllocationFixtures.defaultRule();
        when(rules.currentRule()).thenReturn(rule);
        when(userRepository.findById(2L)).thenReturn(Optional.of(admin));
        when(userRepository.findById(30L)).thenReturn(Optional.of(vendorUser));
        when(vendorUserRepository.findByUser_Id(30L))
                .thenReturn(Optional.of(AllocationFixtures.vendorUser(vendor201, vendorUser)));
        when(requirementRepository.findById(500L)).thenReturn(Optional.of(requirement));
        when(vendorRepository.findById(201L)).thenReturn(Optional.of(vendor201));
        when(vendorRepository.findById(202L)).thenReturn(Optional.of(suspended));
        when(vendorRepository.findById(203L)).thenReturn(Optional.of(vendor203));
        when(matching.scoreVendor(any(), any())).thenAnswer(inv -> suggestion(((Vendor) inv.getArgument(1)).getId(), 80));
        when(allocationRepository.findByReallocatedFromIdIn(any())).thenReturn(List.of());
        when(allocationRepository.save(any())).thenAnswer(inv -> {
            Allocation a = inv.getArgument(0);
            if (a.getId() == null) {
                ReflectionTestUtils.setField(a, "id", idSeq.incrementAndGet());
            }
            saved.add(a);
            return a;
        });
        when(historyRepository.save(any())).thenAnswer(inv -> {
            AllocationHistory h = inv.getArgument(0);
            savedHistory.add(h);
            return h;
        });
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private static VendorSuggestionResponse suggestion(Long vendorId, int score) {
        return new VendorSuggestionResponse(vendorId, "Agency " + vendorId, "GOLD", "Bengaluru", "Karnataka", score, 80,
                100, 100, 70, List.of("Java"), List.of(), "CONFIGURED", true, List.of(), 0, null);
    }

    private AllocateRequest allocateRequest(Long... vendorIds) {
        return new AllocateRequest(List.of(vendorIds), LocalDate.now().plusDays(10), null, null, null, "Urgent");
    }

    private Allocation pendingAllocation(long id, Vendor vendor) {
        Allocation a = AllocationFixtures.allocation(id, requirement, vendor, AllocationStatus.PENDING);
        when(allocationRepository.findById(id)).thenReturn(Optional.of(a));
        return a;
    }

    private static String code(ApiException e) {
        return e.getErrorCode();
    }

    // ------------------------------------------------------------------ allocation (workflow 9.4 steps 1-4)

    @Test
    void allocatesAnOpenRequirementToMultipleApprovedVendorsWithRuleDefaults() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_CREATE");

        List<AllocationResponse> result = service.allocate(500L, allocateRequest(201L, 203L));

        assertEquals(2, result.size());
        assertEquals("PENDING", result.get(0).status());
        assertEquals(10, result.get(0).submissionCap());          // rule default
        assertEquals(72, result.get(0).slaHours());               // rule default
        assertEquals(80, result.get(0).matchScore());
        verify(notifier, times(2)).offered(any());
        assertEquals(2, savedHistory.stream().filter(h -> "ALLOCATED".equals(h.getAction())).count());
        verify(audit, times(2)).record(eq("ALLOCATION"), anyLong(), eq("ALLOCATED"), any(), anyString(), anyString());
    }

    @Test
    void usesTheDeadlineSlaAndCapSuppliedByStaff() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_CREATE");
        LocalDate deadline = LocalDate.now().plusDays(20);

        List<AllocationResponse> result = service.allocate(500L,
                new AllocateRequest(List.of(201L), deadline, 24, 48, 3, null));

        assertEquals(deadline, result.get(0).submissionDeadline());
        assertEquals(48, result.get(0).slaHours());
        assertEquals(3, result.get(0).submissionCap());
        assertEquals(3, result.get(0).remainingSubmissions());
    }

    @Test
    void rejectsAllocationToSuspendedVendor() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_CREATE");

        BusinessRuleException e = assertThrows(BusinessRuleException.class,
                () -> service.allocate(500L, allocateRequest(202L)));

        assertEquals("VENDOR_NOT_ACTIVE", code(e));
        verify(allocationRepository, never()).save(any());
        verify(notifier, never()).offered(any());
    }

    @Test
    void oneIneligibleVendorRejectsTheWholeBatch() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_CREATE");

        assertThrows(BusinessRuleException.class, () -> service.allocate(500L, allocateRequest(201L, 202L)));

        verify(allocationRepository, never()).save(any());
    }

    @Test
    void requirementMustCompleteApprovalBeforeAllocation() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_CREATE");
        requirement.setStatus(RequirementStatus.PENDING_APPROVAL);
        assertEquals("REQUIREMENT_NOT_APPROVED", code(assertThrows(BusinessRuleException.class,
                () -> service.allocate(500L, allocateRequest(201L)))));

        requirement.setStatus(RequirementStatus.DRAFT);
        assertEquals("REQUIREMENT_NOT_APPROVED", code(assertThrows(BusinessRuleException.class,
                () -> service.allocate(500L, allocateRequest(201L)))));

        requirement.setStatus(RequirementStatus.ON_HOLD);
        assertEquals("REQUIREMENT_NOT_OPEN", code(assertThrows(BusinessRuleException.class,
                () -> service.allocate(500L, allocateRequest(201L)))));
    }

    @Test
    void rejectsFilledRequirementsAndUnapprovedClients() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_CREATE");
        requirement.setFilledOpenings(3);
        assertEquals("REQUIREMENT_FILLED", code(assertThrows(BusinessRuleException.class,
                () -> service.allocate(500L, allocateRequest(201L)))));

        requirement.setFilledOpenings(0);
        client.setStatus(ClientStatus.SUSPENDED);
        assertEquals("CLIENT_NOT_APPROVED", code(assertThrows(BusinessRuleException.class,
                () -> service.allocate(500L, allocateRequest(201L)))));
    }

    @Test
    void rejectsDuplicateLiveAllocationToTheSameVendor() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_CREATE");
        when(allocationRepository.existsByRequirement_IdAndVendor_IdAndStatusIn(eq(500L), eq(201L), any())).thenReturn(true);

        DuplicateResourceException e = assertThrows(DuplicateResourceException.class,
                () -> service.allocate(500L, allocateRequest(201L)));

        assertEquals("ALLOCATION_ALREADY_ACTIVE", code(e));
    }

    @Test
    void enforcesTheMaximumNumberOfVendorsPerRequirement() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_CREATE");
        when(allocationRepository.countByRequirement_IdAndStatusIn(eq(500L), any())).thenReturn(5L);

        assertEquals("MAX_VENDORS_EXCEEDED", code(assertThrows(BusinessRuleException.class,
                () -> service.allocate(500L, allocateRequest(201L)))));
    }

    @Test
    void rejectsPastDeadlineAndDeadlineEarlierThanTheResponseWindow() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_CREATE");

        assertEquals("SUBMISSION_DEADLINE_PASSED", code(assertThrows(BusinessRuleException.class,
                () -> service.allocate(500L, new AllocateRequest(List.of(201L), LocalDate.now().minusDays(1),
                        null, null, null, null)))));

        // a 10-day response window cannot end after a deadline that is only 2 days away
        assertEquals("SUBMISSION_DEADLINE_TOO_EARLY", code(assertThrows(BusinessRuleException.class,
                () -> service.allocate(500L, new AllocateRequest(List.of(201L), LocalDate.now().plusDays(2),
                        240, null, null, null)))));
    }

    @Test
    void onlyStaffWithTheCreatePermissionCanAllocate() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_VIEW");
        assertEquals("ACCESS_DENIED", code(assertThrows(ForbiddenOperationException.class,
                () -> service.allocate(500L, allocateRequest(201L)))));

        AllocationFixtures.authenticate(vendorUser, "ALLOCATION_CREATE", "ALLOCATION_RESPOND");
        assertEquals("ACCESS_DENIED", code(assertThrows(ForbiddenOperationException.class,
                () -> service.allocate(500L, allocateRequest(201L)))));
    }

    // ------------------------------------------------------------------ vendor accept / decline (step 5)

    @Test
    void vendorAcceptsAnAllocationAndTheSlaClockStarts() {
        AllocationFixtures.authenticate(vendorUser, "ALLOCATION_RESPOND");
        Allocation a = pendingAllocation(900L, vendor201);

        AllocationResponse response = service.accept(900L);

        assertEquals("ACCEPTED", response.status());
        assertEquals(AllocationStatus.ACCEPTED, a.getStatus());
        assertNotNull(a.getRespondedAt());
        assertEquals(30L, a.getRespondedBy());
        assertTrue(a.getSlaDueAt().isAfter(Instant.now().plus(Duration.ofHours(71))));
        assertEquals("ON_TRACK", response.slaStatus());
        verify(notifier).accepted(a);
        assertTrue(savedHistory.stream().anyMatch(h -> "ACCEPTED".equals(h.getAction())
                && "PENDING".equals(h.getOldStatus()) && "ACCEPTED".equals(h.getNewStatus())));
    }

    @Test
    void vendorCannotRespondToAnotherAgencysAllocation() {
        AllocationFixtures.authenticate(vendorUser, "ALLOCATION_RESPOND");
        Allocation a = pendingAllocation(901L, otherAgency);

        assertEquals("ACCESS_DENIED", code(assertThrows(ForbiddenOperationException.class, () -> service.accept(901L))));
        assertEquals("ACCESS_DENIED", code(assertThrows(ForbiddenOperationException.class,
                () -> service.decline(901L, new AllocationDeclineRequest("No capacity")))));
        assertEquals(AllocationStatus.PENDING, a.getStatus());
    }

    @Test
    void vendorCannotReadAnotherAgencysAllocation() {
        AllocationFixtures.authenticate(vendorUser, "ALLOCATION_VIEW_OWN");
        pendingAllocation(901L, otherAgency);

        assertEquals("ACCESS_DENIED", code(assertThrows(ForbiddenOperationException.class, () -> service.get(901L))));
        assertEquals("ACCESS_DENIED", code(assertThrows(ForbiddenOperationException.class, () -> service.history(901L))));
    }

    @Test
    void staffCannotAcceptOnBehalfOfAVendor() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_RESPOND", "ALLOCATION_MANAGE");
        pendingAllocation(900L, vendor201);

        assertEquals("ACCESS_DENIED", code(assertThrows(ForbiddenOperationException.class, () -> service.accept(900L))));
    }

    @Test
    void acceptIsRefusedAfterTheResponseWindowHasElapsed() {
        AllocationFixtures.authenticate(vendorUser, "ALLOCATION_RESPOND");
        Allocation a = pendingAllocation(900L, vendor201);
        a.setResponseDeadline(Instant.now().minus(Duration.ofMinutes(5)));

        assertEquals("ALLOCATION_RESPONSE_EXPIRED", code(assertThrows(BusinessRuleException.class, () -> service.accept(900L))));
        assertEquals(AllocationStatus.PENDING, a.getStatus());
    }

    @Test
    void acceptIsRefusedWhenAlreadyAnsweredSuspendedOrRequirementNotOpen() {
        AllocationFixtures.authenticate(vendorUser, "ALLOCATION_RESPOND");
        Allocation a = pendingAllocation(900L, vendor201);

        a.setStatus(AllocationStatus.ACCEPTED);
        assertEquals("ALLOCATION_NOT_PENDING", code(assertThrows(BusinessRuleException.class, () -> service.accept(900L))));

        a.setStatus(AllocationStatus.PENDING);
        requirement.setStatus(RequirementStatus.ON_HOLD);
        assertEquals("REQUIREMENT_NOT_OPEN", code(assertThrows(BusinessRuleException.class, () -> service.accept(900L))));

        requirement.setStatus(RequirementStatus.OPEN);
        vendor201.setStatus(VendorStatus.SUSPENDED);
        assertEquals("VENDOR_NOT_ACTIVE", code(assertThrows(BusinessRuleException.class, () -> service.accept(900L))));
    }

    @Test
    void vendorDeclinesWithAReasonAndManualPolicyDoesNotReassign() {
        AllocationFixtures.authenticate(vendorUser, "ALLOCATION_RESPOND");
        Allocation a = pendingAllocation(900L, vendor201);

        AllocationResponse response = service.decline(900L, new AllocationDeclineRequest("  No bench capacity  "));

        assertEquals("DECLINED", response.status());
        assertEquals("No bench capacity", a.getDeclineReason());
        verify(notifier).declined(a);
        verify(matching, never()).rank(any(), anyBoolean());
        assertTrue(response.canReallocate());
    }

    // ------------------------------------------------------------------ reallocation policy

    @Test
    void autoPolicyOffersADeclinedAllocationToTheNextBestUnaskedVendor() {
        AllocationFixtures.authenticate(vendorUser, "ALLOCATION_RESPOND");
        rule.setReallocationPolicy(ReallocationPolicy.AUTO);
        Allocation source = pendingAllocation(900L, vendor201);
        when(allocationRepository.findByRequirement_Id(500L)).thenReturn(List.of(source));
        when(matching.rank(any(), eq(false))).thenReturn(List.of(suggestion(201L, 90), suggestion(203L, 75)));

        service.decline(900L, new AllocationDeclineRequest("Not our domain"));

        Allocation created = saved.stream().filter(x -> x.getId() > 900L).findFirst().orElseThrow();
        assertEquals(203L, created.getVendor().getId());
        assertEquals(900L, created.getReallocatedFromId());
        assertEquals(1, created.getReallocationDepth());
        assertEquals(AllocationStatus.PENDING, created.getStatus());
        verify(notifier).offered(created);
    }

    @Test
    void autoReallocationStopsAtTheConfiguredLimitAndTellsStaff() {
        AllocationFixtures.authenticate(vendorUser, "ALLOCATION_RESPOND");
        rule.setReallocationPolicy(ReallocationPolicy.AUTO);
        rule.setMaxAutoReallocations(2);
        Allocation source = pendingAllocation(900L, vendor201);
        source.setReallocationDepth(2);

        service.decline(900L, new AllocationDeclineRequest("Not our domain"));

        verify(notifier).autoReallocationSkipped(eq(source), anyString());
        verify(notifier, never()).offered(any());
    }

    @Test
    void autoReallocationReportsWhenNoEligibleVendorIsLeft() {
        AllocationFixtures.authenticate(vendorUser, "ALLOCATION_RESPOND");
        rule.setReallocationPolicy(ReallocationPolicy.AUTO);
        Allocation source = pendingAllocation(900L, vendor201);
        when(allocationRepository.findByRequirement_Id(500L)).thenReturn(List.of(source));
        when(matching.rank(any(), eq(false))).thenReturn(List.of(suggestion(201L, 90)));

        AllocationResponse response = service.decline(900L, new AllocationDeclineRequest("Not our domain"));

        assertEquals("DECLINED", response.status());                 // the decline itself still stands
        verify(notifier).autoReallocationSkipped(eq(source), anyString());
    }

    @Test
    void staffReassignADeclinedAllocationToAnotherVendor() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_MANAGE");
        Allocation source = pendingAllocation(900L, vendor201);
        source.setStatus(AllocationStatus.DECLINED);

        AllocationResponse response = service.reallocate(900L,
                new ReallocateRequest(203L, "Declined by first vendor", null, null, null, null, null));

        assertEquals("PENDING", response.status());
        assertEquals(203L, response.vendorId());
        assertEquals(900L, response.reallocatedFromId());
        assertEquals(1, response.reallocationDepth());
        assertEquals(10, response.submissionCap());                    // inherited
        verify(notifier).offered(any());
        assertTrue(savedHistory.stream().anyMatch(h -> "REALLOCATED_TO".equals(h.getAction())));
    }

    @Test
    void reallocationRulesAreEnforced() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_MANAGE");
        Allocation source = pendingAllocation(900L, vendor201);

        source.setStatus(AllocationStatus.ACCEPTED);                  // still live
        assertEquals("ALLOCATION_NOT_REASSIGNABLE", code(assertThrows(BusinessRuleException.class,
                () -> service.reallocate(900L, new ReallocateRequest(203L, "why not", null, null, null, null, null)))));

        source.setStatus(AllocationStatus.DECLINED);                  // same vendor that declined
        assertEquals("REALLOCATION_SAME_VENDOR", code(assertThrows(BusinessRuleException.class,
                () -> service.reallocate(900L, new ReallocateRequest(201L, "again", null, null, null, null, null)))));

        assertEquals("VENDOR_NOT_ACTIVE", code(assertThrows(BusinessRuleException.class,
                () -> service.reallocate(900L, new ReallocateRequest(202L, "suspended", null, null, null, null, null)))));

        when(allocationRepository.existsByReallocatedFromId(900L)).thenReturn(true);   // already passed on
        assertEquals("ALLOCATION_ALREADY_REALLOCATED", code(assertThrows(DuplicateResourceException.class,
                () -> service.reallocate(900L, new ReallocateRequest(203L, "twice", null, null, null, null, null)))));
    }

    @Test
    void expiredOrRevokedAllocationsCanBeReassignedWithNewTerms() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_MANAGE");
        Allocation source = pendingAllocation(900L, vendor201);
        source.setStatus(AllocationStatus.EXPIRED);
        LocalDate newDeadline = LocalDate.now().plusDays(30);

        AllocationResponse response = service.reallocate(900L,
                new ReallocateRequest(201L, "Re-offer after expiry", newDeadline, 24, 96, 4, "Second chance"));

        assertEquals(newDeadline, response.submissionDeadline());
        assertEquals(96, response.slaHours());
        assertEquals(4, response.submissionCap());
    }

    // ------------------------------------------------------------------ revoke / terms

    @Test
    void staffRevokeALiveAllocationButNotAFinishedOne() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_MANAGE");
        Allocation a = pendingAllocation(900L, vendor201);
        a.setStatus(AllocationStatus.ACCEPTED);

        AllocationResponse response = service.revoke(900L, new AllocationRevokeRequest("Client changed scope"));

        assertEquals("REVOKED", response.status());
        assertEquals("Client changed scope", a.getStatusReason());
        verify(notifier).revoked(a, "Client changed scope");

        assertEquals("ALLOCATION_NOT_LIVE", code(assertThrows(BusinessRuleException.class,
                () -> service.revoke(900L, new AllocationRevokeRequest("Again")))));
    }

    @Test
    void changingTermsRecalculatesTheSlaAndProtectsExistingSubmissions() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_MANAGE");
        Allocation a = pendingAllocation(900L, vendor201);
        a.setStatus(AllocationStatus.ACCEPTED);
        Instant accepted = Instant.now().minus(Duration.ofHours(10));
        a.setRespondedAt(accepted);
        a.setSlaDueAt(accepted.plus(Duration.ofHours(72)));
        a.setSubmissionsCount(4);
        LocalDate newDeadline = LocalDate.now().plusDays(15);

        service.updateTerms(900L, new AllocationTermsRequest(newDeadline, 12, 120, null, "Client extended the search"));

        assertEquals(newDeadline, a.getSubmissionDeadline());
        assertEquals(12, a.getSubmissionCap());
        assertEquals(accepted.plus(Duration.ofHours(120)), a.getSlaDueAt());
        verify(notifier).termsChanged(eq(a), anyString());

        assertEquals("CAP_BELOW_SUBMISSIONS", code(assertThrows(BusinessRuleException.class,
                () -> service.updateTerms(900L, new AllocationTermsRequest(newDeadline, 3, null, null, "Too low")))));
        assertEquals("NO_CHANGES", code(assertThrows(BusinessRuleException.class,
                () -> service.updateTerms(900L, new AllocationTermsRequest(newDeadline, 12, null, null, "Nothing")))));
    }

    // ------------------------------------------------------------------ expiry and SLA (system operations)

    @Test
    void unansweredAllocationExpiresAfterItsResponseWindow() {
        Allocation a = pendingAllocation(900L, vendor201);
        a.setResponseDeadline(Instant.now().minus(Duration.ofMinutes(1)));

        service.expire(900L);

        assertEquals(AllocationStatus.EXPIRED, a.getStatus());
        verify(notifier).expired(a);
        assertEquals("System", savedHistory.get(0).getPerformedByName());
    }

    @Test
    void expiryIgnoresAllocationsThatAreNotDue() {
        Allocation a = pendingAllocation(900L, vendor201);          // 24h left

        service.expire(900L);
        assertEquals(AllocationStatus.PENDING, a.getStatus());

        a.setStatus(AllocationStatus.ACCEPTED);
        a.setResponseDeadline(Instant.now().minus(Duration.ofDays(1)));
        service.expire(900L);
        assertEquals(AllocationStatus.ACCEPTED, a.getStatus());
        verify(notifier, never()).expired(any());
    }

    @Test
    void anAcceptedAllocationWithoutSubmissionsBreachesItsSlaOnce() {
        Allocation a = pendingAllocation(900L, vendor201);
        a.setStatus(AllocationStatus.ACCEPTED);
        a.setSlaDueAt(Instant.now().minus(Duration.ofHours(1)));

        service.flagSlaBreach(900L);
        assertNotNull(a.getSlaBreachedAt());
        verify(notifier).slaBreached(a);

        service.flagSlaBreach(900L);                                // already flagged
        verify(notifier, times(1)).slaBreached(a);
    }

    @Test
    void noSlaBreachWhenTheVendorAlreadySubmitted() {
        Allocation a = pendingAllocation(900L, vendor201);
        a.setStatus(AllocationStatus.ACCEPTED);
        a.setSlaDueAt(Instant.now().minus(Duration.ofHours(1)));
        a.setSubmissionsCount(1);

        service.flagSlaBreach(900L);

        assertNull(a.getSlaBreachedAt());
        verify(notifier, never()).slaBreached(any());
    }

    // ------------------------------------------------------------------ visibility (Rule 6, client "View")

    @Test
    void clientsSeeOnlyTheirOwnRequirementsAndNoInternalFields() {
        User clientOwner = TestFixtures.user(10L, "owner@acme.test", TestFixtures.role(4, RoleNames.CLIENT, true), "x");
        clientOwner.setClientId(5L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(clientOwner));
        AllocationFixtures.authenticate(clientOwner);
        Allocation a = AllocationFixtures.allocation(900L, requirement, vendor201, AllocationStatus.DECLINED);
        a.setMatchScore(82);
        a.setNotes("internal note");
        a.setDeclineReason("internal reason");
        when(allocationRepository.findByRequirement_IdOrderByAllocatedAtDescIdDesc(500L)).thenReturn(List.of(a));

        AllocationResponse r = service.listForRequirement(500L).get(0);

        assertNull(r.matchScore());
        assertNull(r.notes());
        assertNull(r.declineReason());
        assertFalse(r.canReallocate());
        assertEquals("DECLINED", r.status());

        clientOwner.setClientId(6L);                                // a different company
        assertEquals("ACCESS_DENIED", code(assertThrows(ForbiddenOperationException.class,
                () -> service.listForRequirement(500L))));
    }

    @Test
    void vendorsCannotListAnotherAgencysAllocationsButCanUseMe() {
        AllocationFixtures.authenticate(vendorUser, "ALLOCATION_VIEW_OWN");
        Allocation accepted = AllocationFixtures.allocation(900L, requirement, vendor201, AllocationStatus.ACCEPTED);
        when(allocationRepository.findByVendor_IdOrderByAllocatedAtDescIdDesc(201L)).thenReturn(List.of(accepted));

        assertEquals("ACCESS_DENIED", code(assertThrows(ForbiddenOperationException.class,
                () -> service.listForVendor("999", null))));

        var own = service.listForVendor("me", null);
        assertEquals(1, own.size());
        assertEquals(900L, own.get(0).allocationId());
        assertEquals(500L, own.get(0).requirementId());
        assertEquals(201L, own.get(0).vendorId());
        assertEquals("ACCEPTED", own.get(0).status());
        assertEquals(LocalDate.now().plusDays(10), own.get(0).submissionDeadline());
        assertTrue(own.get(0).canSubmit());

        assertEquals(1, service.listForVendor("201", null).size());   // own numeric id is fine too
    }

    @Test
    void staffNeedViewPermissionForTheVendorContractEndpoint() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_CREATE");
        assertEquals("ACCESS_DENIED", code(assertThrows(ForbiddenOperationException.class,
                () -> service.listForVendor("201", null))));

        AllocationFixtures.authenticate(admin, "ALLOCATION_VIEW");
        when(vendorRepository.existsById(201L)).thenReturn(true);
        when(allocationRepository.findByVendor_IdOrderByAllocatedAtDescIdDesc(201L)).thenReturn(List.of());
        assertTrue(service.listForVendor("201", null).isEmpty());
    }
}
