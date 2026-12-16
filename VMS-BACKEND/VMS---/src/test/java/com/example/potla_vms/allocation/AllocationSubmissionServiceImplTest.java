package com.example.potla_vms.allocation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.example.potla_vms.allocation.dto.SubmissionEligibilityResponse;
import com.example.potla_vms.allocation.entity.Allocation;
import com.example.potla_vms.allocation.entity.AllocationStatus;
import com.example.potla_vms.allocation.repository.AllocationRepository;
import com.example.potla_vms.allocation.service.impl.AllocationSubmissionServiceImpl;
import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.client.entity.ClientStatus;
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
import com.example.potla_vms.vendor.repository.VendorUserRepository;

/** The server-side gate Module 6 relies on when a vendor submits a candidate. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AllocationSubmissionServiceImplTest {

    @Mock AllocationRepository allocationRepository;
    @Mock VendorUserRepository vendorUserRepository;

    private AllocationSubmissionServiceImpl service;
    private Requirement requirement;
    private Vendor vendor;
    private Allocation accepted;

    @BeforeEach
    void setUp() {
        service = new AllocationSubmissionServiceImpl(allocationRepository, vendorUserRepository);
        requirement = AllocationFixtures.requirement(500L, ClientFixtures.client(5L, ClientStatus.APPROVED),
                RequirementStatus.OPEN);
        vendor = VendorFixtures.vendor(201L, VendorStatus.APPROVED);
        User vendorUser = TestFixtures.user(30L, "vik@tb.test", TestFixtures.role(3, RoleNames.VENDOR, true), "x");
        when(vendorUserRepository.findByUser_Id(30L))
                .thenReturn(Optional.of(AllocationFixtures.vendorUser(vendor, vendorUser)));

        accepted = AllocationFixtures.allocation(900L, requirement, vendor, AllocationStatus.ACCEPTED);
        accepted.setSlaDueAt(Instant.now().plus(Duration.ofHours(60)));
        when(allocationRepository.findFirstByRequirement_IdAndVendor_IdAndStatusOrderByIdDesc(500L, 201L,
                AllocationStatus.ACCEPTED)).thenReturn(Optional.of(accepted));
        when(allocationRepository.findById(900L)).thenReturn(Optional.of(accepted));
    }

    private String blockedWith() {
        return assertThrows(BusinessRuleException.class, () -> service.assertCanSubmit(500L, 30L)).getErrorCode();
    }

    @Test
    void acceptedAllocationWithinDeadlineAndCapIsEligible() {
        SubmissionEligibilityResponse r = service.assertCanSubmit(500L, 30L);

        assertTrue(r.eligible());
        assertEquals(900L, r.allocationId());
        assertEquals(201L, r.vendorId());
        assertEquals(10, r.remainingSubmissions());
        assertEquals(LocalDate.now().plusDays(10), r.submissionDeadline());
    }

    @Test
    void deadlineDayItselfIsStillOpenButTheNextDayIsNot() {
        accepted.setSubmissionDeadline(LocalDate.now());
        assertTrue(service.checkEligibility(500L, 30L).eligible());

        accepted.setSubmissionDeadline(LocalDate.now().minusDays(1));
        assertEquals("ALLOCATION_DEADLINE_PASSED", blockedWith());
    }

    @Test
    void submissionCapIsEnforced() {
        accepted.setSubmissionsCount(10);

        assertEquals("SUBMISSION_CAP_REACHED", blockedWith());
        assertEquals(0, service.checkEligibility(500L, 30L).remainingSubmissions());
    }

    @Test
    void requirementMustStillBeOpenWithOpeningsLeft() {
        requirement.setStatus(RequirementStatus.ON_HOLD);
        assertEquals("REQUIREMENT_NOT_OPEN", blockedWith());

        requirement.setStatus(RequirementStatus.CLOSED);
        assertEquals("REQUIREMENT_NOT_OPEN", blockedWith());

        requirement.setStatus(RequirementStatus.OPEN);
        requirement.setFilledOpenings(3);
        assertEquals("REQUIREMENT_FILLED", blockedWith());
    }

    @Test
    void suspendedVendorCannotSubmit() {
        vendor.setStatus(VendorStatus.SUSPENDED);

        assertEquals("VENDOR_NOT_ACTIVE", blockedWith());
    }

    @Test
    void pendingAllocationMustBeAcceptedFirst() {
        Allocation pending = AllocationFixtures.allocation(901L, requirement, vendor, AllocationStatus.PENDING);
        when(allocationRepository.findFirstByRequirement_IdAndVendor_IdAndStatusOrderByIdDesc(500L, 201L,
                AllocationStatus.ACCEPTED)).thenReturn(Optional.empty());
        when(allocationRepository.findFirstByRequirement_IdAndVendor_IdAndStatusOrderByIdDesc(500L, 201L,
                AllocationStatus.PENDING)).thenReturn(Optional.of(pending));

        assertEquals("ALLOCATION_NOT_ACCEPTED", blockedWith());
    }

    @Test
    void requirementNotAllocatedToTheAgencyIsForbidden() {
        when(allocationRepository.findFirstByRequirement_IdAndVendor_IdAndStatusOrderByIdDesc(eq(500L), eq(201L), any()))
                .thenReturn(Optional.empty());

        ForbiddenOperationException e = assertThrows(ForbiddenOperationException.class,
                () -> service.assertCanSubmit(500L, 30L));

        assertEquals("ALLOCATION_NOT_FOUND", e.getErrorCode());
    }

    @Test
    void nonVendorUsersAreRejected() {
        ForbiddenOperationException e = assertThrows(ForbiddenOperationException.class,
                () -> service.assertCanSubmit(500L, 99L));

        assertEquals("NOT_A_VENDOR_USER", e.getErrorCode());
    }

    @Test
    void registeringASubmissionConsumesOneSlotAtomically() {
        when(allocationRepository.incrementSubmissions(eq(900L), eq(AllocationStatus.ACCEPTED), any())).thenAnswer(inv -> {
            accepted.setSubmissionsCount(accepted.getSubmissionsCount() + 1);
            return 1;
        });

        SubmissionEligibilityResponse r = service.registerSubmission(500L, 30L);

        assertEquals(1, r.submissionsUsed());
        assertEquals(9, r.remainingSubmissions());
        assertNotNull(r.allocationId());
    }

    @Test
    void aLostRaceAgainstTheCapIsReportedAsCapReached() {
        when(allocationRepository.incrementSubmissions(eq(900L), eq(AllocationStatus.ACCEPTED), any())).thenReturn(0);

        BusinessRuleException e = assertThrows(BusinessRuleException.class, () -> service.registerSubmission(500L, 30L));

        assertEquals("SUBMISSION_CAP_REACHED", e.getErrorCode());
    }

    @Test
    void registerIsRefusedBeforeTouchingTheCounterWhenNotEligible() {
        accepted.setSubmissionDeadline(LocalDate.now().minusDays(1));

        assertThrows(BusinessRuleException.class, () -> service.registerSubmission(500L, 30L));

        verify(allocationRepository, never()).incrementSubmissions(any(), any(), any());
    }

    @Test
    void aFirstSubmissionAfterTheSlaIsRecordedAsABreach() {
        accepted.setSlaDueAt(Instant.now().minus(Duration.ofHours(2)));
        when(allocationRepository.incrementSubmissions(eq(900L), eq(AllocationStatus.ACCEPTED), any())).thenAnswer(inv -> {
            accepted.setSubmissionsCount(1);
            return 1;
        });

        service.registerSubmission(500L, 30L);

        assertNotNull(accepted.getSlaBreachedAt());
        verify(allocationRepository).save(accepted);
    }

    @Test
    void aSubmissionWithinTheSlaLeavesItUnbreached() {
        when(allocationRepository.incrementSubmissions(eq(900L), eq(AllocationStatus.ACCEPTED), any())).thenAnswer(inv -> {
            accepted.setSubmissionsCount(1);
            return 1;
        });

        service.registerSubmission(500L, 30L);

        assertFalse(accepted.getSlaBreachedAt() != null);
    }

    @Test
    void releasingASubmissionGivesTheSlotBack() {
        service.releaseSubmission(900L);

        verify(allocationRepository).decrementSubmissions(900L);
    }
}
