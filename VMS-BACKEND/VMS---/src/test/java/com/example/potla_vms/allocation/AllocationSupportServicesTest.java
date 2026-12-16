package com.example.potla_vms.allocation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;

import com.example.potla_vms.allocation.dto.AllocationResponse;
import com.example.potla_vms.allocation.dto.AllocationRuleRequest;
import com.example.potla_vms.allocation.dto.VendorCapabilityRequest;
import com.example.potla_vms.allocation.dto.VendorCapabilityResponse;
import com.example.potla_vms.allocation.entity.Allocation;
import com.example.potla_vms.allocation.entity.AllocationRule;
import com.example.potla_vms.allocation.entity.AllocationStatus;
import com.example.potla_vms.allocation.entity.ReallocationPolicy;
import com.example.potla_vms.allocation.entity.VendorCapability;
import com.example.potla_vms.allocation.mapper.AllocationMapper;
import com.example.potla_vms.allocation.repository.AllocationRepository;
import com.example.potla_vms.allocation.repository.AllocationRuleRepository;
import com.example.potla_vms.allocation.repository.VendorCapabilityRepository;
import com.example.potla_vms.allocation.service.AllocationAccess;
import com.example.potla_vms.allocation.service.AllocationService;
import com.example.potla_vms.allocation.service.impl.AllocationHistoryPerformanceProvider;
import com.example.potla_vms.allocation.service.impl.AllocationRequirementChecker;
import com.example.potla_vms.allocation.service.impl.AllocationRuleServiceImpl;
import com.example.potla_vms.allocation.service.impl.AllocationScheduler;
import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.client.entity.ClientStatus;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.requirement.entity.Requirement;
import com.example.potla_vms.requirement.entity.RequirementStatus;
import com.example.potla_vms.support.AllocationFixtures;
import com.example.potla_vms.support.ClientFixtures;
import com.example.potla_vms.support.TestFixtures;
import com.example.potla_vms.support.VendorFixtures;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorStatus;
import com.example.potla_vms.vendor.entity.VendorTier;
import com.example.potla_vms.vendor.repository.VendorRepository;
import com.example.potla_vms.vendor.repository.VendorUserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AllocationSupportServicesTest {

    @Mock AllocationRepository allocationRepository;
    @Mock AllocationRuleRepository ruleRepository;
    @Mock VendorCapabilityRepository capabilityRepository;
    @Mock VendorRepository vendorRepository;
    @Mock VendorUserRepository vendorUserRepository;
    @Mock UserRepository userRepository;
    @Mock AuditLogService audit;
    @Mock AllocationService allocationService;

    private Requirement requirement;
    private Vendor vendor;
    private User admin;
    private User vendorUser;

    @BeforeEach
    void setUp() {
        requirement = AllocationFixtures.requirement(500L, ClientFixtures.client(5L, ClientStatus.APPROVED),
                RequirementStatus.OPEN);
        vendor = VendorFixtures.vendor(201L, VendorStatus.APPROVED);
        admin = TestFixtures.user(2L, "admin@vms.test", TestFixtures.role(2, RoleNames.ADMIN, true), "x");
        vendorUser = TestFixtures.user(30L, "vik@tb.test", TestFixtures.role(3, RoleNames.VENDOR, true), "x");
        when(userRepository.findById(2L)).thenReturn(Optional.of(admin));
        when(userRepository.findById(30L)).thenReturn(Optional.of(vendorUser));
        when(ruleRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private AllocationRuleServiceImpl ruleService() {
        return new AllocationRuleServiceImpl(ruleRepository, capabilityRepository, vendorRepository,
                new AllocationAccess(userRepository, vendorUserRepository), audit);
    }

    private static AllocationRuleRequest ruleRequest(int skill, int location, int tier, int performance, String minTier,
                                                     String policy) {
        return new AllocationRuleRequest("Tuned rules", skill, location, tier, performance, 60, minTier, 40, true, 36,
                96, 8, 4, policy, 3);
    }

    // ------------------------------------------------------------------ mapper: deadline and SLA tracking

    @Test
    void mapperDerivesDeadlineAndSlaStates() {
        Instant now = Instant.now();
        LocalDate today = LocalDate.now();
        Allocation a = AllocationFixtures.allocation(900L, requirement, vendor, AllocationStatus.ACCEPTED);
        a.setSlaDueAt(now.plus(Duration.ofHours(60)));

        a.setSubmissionDeadline(today.plusDays(10));
        AllocationResponse onTrack = AllocationMapper.toResponse(a, null, false, now, today, 2);
        assertEquals("ON_TRACK", onTrack.deadlineState());
        assertEquals("ON_TRACK", onTrack.slaStatus());

        a.setSubmissionDeadline(today.plusDays(2));
        assertEquals("DUE_SOON", AllocationMapper.toResponse(a, null, false, now, today, 2).deadlineState());

        a.setSubmissionDeadline(today.minusDays(1));
        assertEquals("OVERDUE", AllocationMapper.toResponse(a, null, false, now, today, 2).deadlineState());

        a.setSlaDueAt(now.plus(Duration.ofHours(10)));                 // 10h left of a 72h window (< 25%)
        assertEquals("AT_RISK", AllocationMapper.toResponse(a, null, false, now, today, 2).slaStatus());

        a.setSlaDueAt(now.minus(Duration.ofHours(1)));
        assertEquals("BREACHED", AllocationMapper.toResponse(a, null, false, now, today, 2).slaStatus());

        a.setSubmissionsCount(2);                                       // submitted in time: SLA met
        a.setSlaDueAt(now.plus(Duration.ofHours(60)));
        assertEquals("MET", AllocationMapper.toResponse(a, null, false, now, today, 2).slaStatus());
    }

    @Test
    void pendingAndFinishedAllocationsHaveNoLiveTracking() {
        Instant now = Instant.now();
        LocalDate today = LocalDate.now();
        Allocation pending = AllocationFixtures.allocation(900L, requirement, vendor, AllocationStatus.PENDING);
        AllocationResponse p = AllocationMapper.toResponse(pending, null, false, now, today, 2);
        assertEquals("NOT_STARTED", p.slaStatus());
        assertFalse(p.responseOverdue());

        pending.setResponseDeadline(now.minus(Duration.ofMinutes(1)));
        assertTrue(AllocationMapper.toResponse(pending, null, false, now, today, 2).responseOverdue());

        Allocation declined = AllocationFixtures.allocation(901L, requirement, vendor, AllocationStatus.DECLINED);
        AllocationResponse d = AllocationMapper.toResponse(declined, null, false, now, today, 2);
        assertEquals("NOT_APPLICABLE", d.deadlineState());
        assertEquals("NOT_APPLICABLE", d.slaStatus());
        assertTrue(d.canReallocate());
        assertFalse(AllocationMapper.toResponse(declined, 950L, false, now, today, 2).canReallocate());
    }

    // ------------------------------------------------------------------ performance

    @Test
    void performanceIsNeutralWithoutEnoughHistoryAndDerivedFromResponsesAndSlaOtherwise() {
        AllocationHistoryPerformanceProvider provider =
                new AllocationHistoryPerformanceProvider(allocationRepository, AllocationFixtures.settings());
        when(allocationRepository.countByVendorAndStatus(anyCollection())).thenReturn(List.of(
                new Object[] {201L, AllocationStatus.ACCEPTED, 2L},          // only 2 answered: neutral
                new Object[] {202L, AllocationStatus.ACCEPTED, 8L},
                new Object[] {202L, AllocationStatus.DECLINED, 1L},
                new Object[] {202L, AllocationStatus.EXPIRED, 1L},
                new Object[] {202L, AllocationStatus.PENDING, 5L}));          // pending never counts
        when(allocationRepository.countSlaBreachesByVendor(anyCollection()))
                .thenReturn(List.<Object[]>of(new Object[] {202L, 2L}));

        var scores = provider.scores(List.of(201L, 202L, 203L));

        assertEquals(70, scores.get(201L));                                  // neutral
        assertEquals(70, scores.get(203L));                                  // no history at all
        // 8 of 10 answered accepted, 2 of 8 accepted breached: 0.6*80 + 0.4*75 = 78
        assertEquals(78, scores.get(202L));
    }

    // ------------------------------------------------------------------ requirement visibility hook (Module 4)

    @Test
    void vendorUsersSeeRequirementsOnlyWhileTheirAgencyHoldsALiveAllocation() {
        AllocationRequirementChecker checker = new AllocationRequirementChecker(allocationRepository, vendorUserRepository);
        when(vendorUserRepository.findByUser_Id(30L))
                .thenReturn(Optional.of(AllocationFixtures.vendorUser(vendor, vendorUser)));
        when(allocationRepository.existsVisibleToVendor(eq(500L), eq(201L), anyCollection(), eq(VendorStatus.APPROVED)))
                .thenReturn(true);
        when(allocationRepository.findVisibleRequirementIds(eq(201L), anyCollection(), eq(VendorStatus.APPROVED)))
                .thenReturn(List.of(500L, 501L));

        assertTrue(checker.isAllocatedToVendor(500L, 30L));
        assertFalse(checker.isAllocatedToVendor(777L, 30L));
        assertEquals(Set.of(500L, 501L), checker.allocatedRequirementIdsForVendor(30L));
        assertFalse(checker.isAllocatedToVendor(500L, 99L));               // not a vendor user
        assertTrue(checker.allocatedRequirementIdsForVendor(99L).isEmpty());
    }

    // ------------------------------------------------------------------ scheduler

    @Test
    void schedulerKeepsGoingWhenOneAllocationFails() {
        AllocationScheduler scheduler = new AllocationScheduler(allocationService, AllocationFixtures.settings());
        when(allocationService.findExpirableIds(100)).thenReturn(List.of(1L, 2L));
        when(allocationService.findSlaBreachIds(100)).thenReturn(List.of(3L));
        doThrow(new IllegalStateException("boom")).when(allocationService).expire(1L);

        scheduler.runOnce();

        verify(allocationService).expire(2L);
        verify(allocationService).flagSlaBreach(3L);
    }

    // ------------------------------------------------------------------ matching rules and vendor capabilities

    @Test
    void rulesFallBackToBuiltInDefaultsAndOnlyRuleManagersCanChangeThem() {
        when(ruleRepository.findFirstByActiveTrueOrderByIdAsc()).thenReturn(Optional.empty());
        AllocationFixtures.authenticate(admin, "ALLOCATION_VIEW");

        var shown = ruleService().getRule();
        assertEquals(50, shown.skillWeight());
        assertEquals("MANUAL", shown.reallocationPolicy());

        assertThrows(ForbiddenOperationException.class,
                () -> ruleService().updateRule(ruleRequest(40, 20, 20, 20, "SILVER", "AUTO")));
    }

    @Test
    void ruleManagerUpdatesWeightsThresholdsAndPolicy() {
        AllocationRule stored = AllocationFixtures.defaultRule();
        when(ruleRepository.findFirstByActiveTrueOrderByIdAsc()).thenReturn(Optional.of(stored));
        AllocationFixtures.authenticate(admin, "ALLOCATION_RULE_MANAGE");

        var response = ruleService().updateRule(ruleRequest(40, 20, 20, 20, "silver", "auto"));

        assertEquals(40, stored.getSkillWeight());
        assertEquals(VendorTier.SILVER, stored.getMinTier());
        assertEquals(ReallocationPolicy.AUTO, stored.getReallocationPolicy());
        assertEquals(36, stored.getDefaultResponseHours());
        assertEquals("SILVER", response.minTier());
        assertEquals("AUTO", response.reallocationPolicy());
        verify(audit).record(eq("ALLOCATION_RULE"), any(), eq("RULES_UPDATED"), any(), any(), any());
    }

    @Test
    void invalidRuleValuesAreRejected() {
        when(ruleRepository.findFirstByActiveTrueOrderByIdAsc()).thenReturn(Optional.of(AllocationFixtures.defaultRule()));
        AllocationFixtures.authenticate(admin, "ALLOCATION_RULE_MANAGE");

        assertEquals("INVALID_WEIGHTS", assertThrows(BusinessRuleException.class,
                () -> ruleService().updateRule(ruleRequest(0, 0, 0, 0, null, "MANUAL"))).getErrorCode());
        assertEquals("INVALID_MIN_TIER", assertThrows(BusinessRuleException.class,
                () -> ruleService().updateRule(ruleRequest(40, 20, 20, 20, "PLATINUM", "MANUAL"))).getErrorCode());
        assertEquals("INVALID_REALLOCATION_POLICY", assertThrows(BusinessRuleException.class,
                () -> ruleService().updateRule(ruleRequest(40, 20, 20, 20, null, "SOMETIMES"))).getErrorCode());
    }

    @Test
    void vendorCapabilitiesAreTrimmedDeduplicatedAndReplaced() {
        when(vendorRepository.findById(201L)).thenReturn(Optional.of(vendor));
        when(capabilityRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
        AllocationFixtures.authenticate(admin, "ALLOCATION_RULE_MANAGE");

        VendorCapabilityResponse response = ruleService().updateCapabilities(201L,
                new VendorCapabilityRequest(List.of(" Java ", "java", "Spring Boot", " "), List.of("Bengaluru", "BENGALURU")));

        assertEquals(List.of("Java", "Spring Boot"), response.skills());
        assertEquals(List.of("Bengaluru"), response.locations());
        verify(capabilityRepository).deleteAllByVendorId(201L);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<VendorCapability>> captor = ArgumentCaptor.forClass(List.class);
        verify(capabilityRepository).saveAll(captor.capture());
        assertEquals(3, captor.getValue().size());
    }

    @Test
    void vendorCapabilitiesRequirePermissionAndSensibleValues() {
        when(vendorRepository.findById(201L)).thenReturn(Optional.of(vendor));
        AllocationFixtures.authenticate(admin, "ALLOCATION_VIEW");
        assertThrows(ForbiddenOperationException.class,
                () -> ruleService().updateCapabilities(201L, new VendorCapabilityRequest(List.of("Java"), List.of())));

        AllocationFixtures.authenticate(admin, "ALLOCATION_RULE_MANAGE");
        assertEquals("INVALID_CAPABILITY", assertThrows(BusinessRuleException.class,
                () -> ruleService().updateCapabilities(201L,
                        new VendorCapabilityRequest(List.of("x".repeat(101)), List.of()))).getErrorCode());
        verify(capabilityRepository, never()).saveAll(any());
    }
}
