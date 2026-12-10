package com.example.potla_vms.requirement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.potla_vms.auth.entity.Role;
import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.entity.ClientStatus;
import com.example.potla_vms.client.repository.ClientRepository;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.document.DocumentService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.common.exception.ValidationException;
import com.example.potla_vms.common.security.AuthenticatedUser;
import com.example.potla_vms.requirement.dto.ApprovalDecisionRequest;
import com.example.potla_vms.requirement.dto.RequirementRequest;
import com.example.potla_vms.requirement.dto.RequirementSkillRequest;
import com.example.potla_vms.requirement.dto.RequirementStatusChangeRequest;
import com.example.potla_vms.requirement.entity.ApprovalLevel;
import com.example.potla_vms.requirement.entity.ApprovalStatus;
import com.example.potla_vms.requirement.entity.ApproverType;
import com.example.potla_vms.requirement.entity.EmploymentType;
import com.example.potla_vms.requirement.entity.ProficiencyLevel;
import com.example.potla_vms.requirement.entity.Requirement;
import com.example.potla_vms.requirement.entity.RequirementApproval;
import com.example.potla_vms.requirement.entity.RequirementHistory;
import com.example.potla_vms.requirement.entity.RequirementSkill;
import com.example.potla_vms.requirement.entity.RequirementStatus;
import com.example.potla_vms.requirement.entity.SkillType;
import com.example.potla_vms.requirement.entity.WorkMode;
import com.example.potla_vms.requirement.repository.ApprovalLevelRepository;
import com.example.potla_vms.requirement.repository.RequirementApprovalRepository;
import com.example.potla_vms.requirement.repository.RequirementHistoryRepository;
import com.example.potla_vms.requirement.repository.RequirementRepository;
import com.example.potla_vms.requirement.repository.RequirementSkillRepository;
import com.example.potla_vms.requirement.service.RequirementAllocationChecker;
import com.example.potla_vms.requirement.service.RequirementNotifier;
import com.example.potla_vms.requirement.service.impl.RequirementServiceImpl;
import com.example.potla_vms.support.ClientFixtures;
import com.example.potla_vms.support.TestFixtures;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RequirementServiceImplTest {

    @Mock RequirementRepository requirementRepository;
    @Mock RequirementSkillRepository skillRepository;
    @Mock ApprovalLevelRepository levelRepository;
    @Mock RequirementApprovalRepository approvalRepository;
    @Mock RequirementHistoryRepository historyRepository;
    @Mock ClientRepository clientRepository;
    @Mock UserRepository userRepository;
    @Mock DocumentService documentService;
    @Mock AuditLogService audit;
    @Mock RequirementNotifier notifier;
    @Mock RequirementAllocationChecker allocationChecker;

    private RequirementServiceImpl service;

    private Client approvedClient;
    private User clientAdminUser;
    private User clientRecruiterUser;
    private User superAdminUser;
    private User vendorUser;

    private final List<Requirement> savedRequirements = new ArrayList<>();
    private final List<RequirementSkill> savedSkills = new ArrayList<>();
    private final List<RequirementApproval> savedApprovals = new ArrayList<>();
    private final List<RequirementHistory> savedHistory = new ArrayList<>();
    private final AtomicLong idSeq = new AtomicLong(100);

    @BeforeEach
    void setUp() {
        service = new RequirementServiceImpl(
                requirementRepository, skillRepository, levelRepository, approvalRepository,
                historyRepository, clientRepository, userRepository, documentService,
                audit, notifier, allocationChecker);

        approvedClient = ClientFixtures.client(5L, ClientStatus.APPROVED);
        Role clientRole = TestFixtures.role(4, RoleNames.CLIENT, true);
        Role superAdminRole = TestFixtures.role(1, RoleNames.SUPER_ADMIN, true);
        Role vendorRole = TestFixtures.role(3, RoleNames.VENDOR, true);

        clientAdminUser = TestFixtures.user(10L, "admin@acme.test", clientRole, "x");
        clientAdminUser.setFullName("Olivia Owner");
        clientAdminUser.setClientId(5L);
        clientAdminUser.setClientAdmin(true);

        clientRecruiterUser = TestFixtures.user(11L, "recruiter@acme.test", clientRole, "x");
        clientRecruiterUser.setFullName("Rita Recruiter");
        clientRecruiterUser.setClientId(5L);
        clientRecruiterUser.setClientAdmin(false);

        superAdminUser = TestFixtures.user(1L, "boss@vms.test", superAdminRole, "x");
        superAdminUser.setFullName("Sam Boss");

        vendorUser = TestFixtures.user(20L, "vendor@staffing.test", vendorRole, "x");
        vendorUser.setFullName("Victor Vendor");

        when(clientRepository.findById(5L)).thenReturn(Optional.of(approvedClient));
        when(userRepository.findById(10L)).thenReturn(Optional.of(clientAdminUser));
        when(userRepository.findById(11L)).thenReturn(Optional.of(clientRecruiterUser));
        when(userRepository.findById(1L)).thenReturn(Optional.of(superAdminUser));
        when(userRepository.findById(20L)).thenReturn(Optional.of(vendorUser));

        when(documentService.list(any(), anyLong())).thenReturn(List.of());

        when(requirementRepository.save(any())).thenAnswer(inv -> {
            Requirement r = inv.getArgument(0);
            if (r.getId() == null) {
                ReflectionTestUtils.setField(r, "id", idSeq.incrementAndGet());
                savedRequirements.add(r);
            }
            return r;
        });
        when(requirementRepository.findById(anyLong())).thenAnswer(inv -> {
            Long id = inv.getArgument(0);
            return savedRequirements.stream().filter(r -> id.equals(r.getId())).findFirst();
        });

        when(skillRepository.save(any())).thenAnswer(inv -> {
            RequirementSkill s = inv.getArgument(0);
            if (s.getId() == null) ReflectionTestUtils.setField(s, "id", idSeq.incrementAndGet());
            savedSkills.add(s);
            return s;
        });
        when(skillRepository.findByRequirement_IdOrderBySkillTypeAscIdAsc(anyLong())).thenAnswer(inv -> {
            Long reqId = inv.getArgument(0);
            return savedSkills.stream().filter(s -> reqId.equals(s.getRequirement().getId())).toList();
        });
        org.mockito.Mockito.doAnswer(inv -> {
            Long reqId = inv.getArgument(0);
            savedSkills.removeIf(s -> reqId.equals(s.getRequirement().getId()));
            return null;
        }).when(skillRepository).deleteByRequirement_Id(anyLong());

        when(approvalRepository.save(any())).thenAnswer(inv -> {
            RequirementApproval a = inv.getArgument(0);
            if (a.getId() == null) ReflectionTestUtils.setField(a, "id", idSeq.incrementAndGet());
            if (!savedApprovals.contains(a)) savedApprovals.add(a);
            return a;
        });
        when(approvalRepository.findByRequirement_IdOrderByApprovalCycleDescLevelOrderAsc(anyLong())).thenAnswer(inv -> {
            Long reqId = inv.getArgument(0);
            return savedApprovals.stream().filter(a -> reqId.equals(a.getRequirement().getId())).toList();
        });
        when(approvalRepository.findByRequirement_IdAndApprovalCycleAndLevelOrder(anyLong(), any(Integer.class), any(Integer.class)))
                .thenAnswer(inv -> {
                    Long reqId = inv.getArgument(0);
                    int cycle = inv.getArgument(1);
                    int order = inv.getArgument(2);
                    return savedApprovals.stream()
                            .filter(a -> reqId.equals(a.getRequirement().getId())
                                    && a.getApprovalCycle() == cycle
                                    && a.getLevelOrder() == order)
                            .findFirst();
                });
        when(approvalRepository.findByRequirement_IdAndApprovalCycleAndStatus(anyLong(), any(Integer.class), any()))
                .thenAnswer(inv -> {
                    Long reqId = inv.getArgument(0);
                    int cycle = inv.getArgument(1);
                    ApprovalStatus st = inv.getArgument(2);
                    return savedApprovals.stream()
                            .filter(a -> reqId.equals(a.getRequirement().getId())
                                    && a.getApprovalCycle() == cycle
                                    && a.getStatus() == st)
                            .toList();
                });

        when(historyRepository.save(any())).thenAnswer(inv -> {
            RequirementHistory h = inv.getArgument(0);
            if (h.getId() == null) ReflectionTestUtils.setField(h, "id", idSeq.incrementAndGet());
            savedHistory.add(h);
            return h;
        });
        when(historyRepository.findByRequirement_IdOrderByCreatedAtDescIdDesc(anyLong())).thenAnswer(inv -> {
            Long reqId = inv.getArgument(0);
            return savedHistory.stream().filter(h -> reqId.equals(h.getRequirement().getId())).toList();
        });

        // Default single-level Super Admin approval
        ApprovalLevel lvl1 = level(1, "Super Admin Approval", ApproverType.SUPER_ADMIN, null);
        when(levelRepository.findByClientIdAndActiveTrueOrderByLevelOrderAsc(5L)).thenReturn(List.of());
        when(levelRepository.findByClientIdIsNullAndActiveTrueOrderByLevelOrderAsc()).thenReturn(List.of(lvl1));
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void signIn(User u, String... authorities) {
        var auths = java.util.Arrays.stream(authorities).map(SimpleGrantedAuthority::new).toList();
        var principal = new AuthenticatedUser(u.getId(), u.getEmail(), u.getFullName(), u.getRole().getName(), "sess-1");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, auths));
    }

    private static ApprovalLevel level(int order, String name, ApproverType type, Long userId) {
        ApprovalLevel l = new ApprovalLevel();
        l.setLevelOrder(order);
        l.setLevelName(name);
        l.setApproverType(type);
        l.setApproverUserId(userId);
        l.setActive(true);
        return l;
    }

    private static RequirementRequest javaDevRequest(boolean submit) {
        return new RequirementRequest(
                null,
                "Java Developer",
                "Backend Engineering",
                "Build and maintain Java Spring Boot services.",
                "Code reviews and REST API design",
                "B.Tech / B.E.",
                "OCP Java",
                new BigDecimal("3.0"),
                new BigDecimal("6.0"),
                "Bengaluru",
                WorkMode.HYBRID,
                EmploymentType.FULL_TIME,
                new BigDecimal("1200000"),
                new BigDecimal("1800000"),
                "INR",
                3,
                30,
                null,
                null,
                List.of(
                        new RequirementSkillRequest("Java", SkillType.MANDATORY, new BigDecimal("3.0"), ProficiencyLevel.ADVANCED),
                        new RequirementSkillRequest("Spring Boot", SkillType.MANDATORY, new BigDecimal("2.0"), ProficiencyLevel.INTERMEDIATE),
                        new RequirementSkillRequest("Docker", SkillType.OPTIONAL, null, null)),
                submit);
    }

    @Test
    void businessRule3BlocksUnapprovedClientFromCreatingRequirements() {
        approvedClient.setStatus(ClientStatus.PENDING);
        signIn(clientAdminUser);
        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.create(javaDevRequest(false)));
        assertEquals("CLIENT_NOT_APPROVED", ex.getErrorCode());
    }

    @Test
    void createWithInvalidBudgetReturnsValidationError() {
        signIn(clientAdminUser);
        RequirementRequest bad = new RequirementRequest(
                null, "Java Developer", null, "JD", null, null, null,
                new BigDecimal("2.0"), new BigDecimal("5.0"), "Bengaluru",
                WorkMode.REMOTE, EmploymentType.FULL_TIME,
                new BigDecimal("3000000"), new BigDecimal("2000000"), "INR",
                2, 30, null, null,
                List.of(new RequirementSkillRequest("Java", SkillType.MANDATORY, null, null)), false);

        ValidationException ex = assertThrows(ValidationException.class, () -> service.create(bad));
        assertEquals("VALIDATION_FAILED", ex.getErrorCode());
        assertTrue(ex.getErrors().containsKey("minCtc"));
    }

    @Test
    void acceptanceScenarioClientCreatesJavaDeveloperAndSuperAdminApproves() {
        // Step 3: Client creates a Java Developer requirement (Draft -> Submit)
        signIn(clientRecruiterUser);
        var draft = service.create(javaDevRequest(false));
        assertEquals("DRAFT", draft.status());
        assertFalse(draft.eligibleForAllocation());
        assertTrue(draft.requirementCode().startsWith("REQ-"));
        assertTrue(savedApprovals.isEmpty());

        var submitted = service.submit(draft.id());
        assertEquals("PENDING_APPROVAL", submitted.status());
        assertEquals(1, submitted.currentApprovalLevel());
        assertEquals(1, submitted.totalApprovalLevels());
        assertEquals(1, submitted.approvals().size());
        assertEquals("PENDING", submitted.approvals().get(0).status());
        verify(notifier).notifyPendingApprover(any(), any());

        // Step 4: Super Admin approves the requirement
        signIn(superAdminUser, "REQUIREMENT_VIEW", "REQUIREMENT_APPROVE");
        var approved = service.approve(draft.id(), new ApprovalDecisionRequest("Approved for vendor allocation"));
        assertEquals("OPEN", approved.status());
        assertTrue(approved.eligibleForAllocation());
        assertNotNull(approved.approvedAt());
        assertNull(approved.currentApprovalLevel());
        assertEquals("APPROVED", approved.approvals().get(0).status());
        assertEquals("Approved for vendor allocation", approved.approvals().get(0).comments());
        verify(notifier).notifyApproved(any());
    }

    @Test
    void multiLevelApprovalProgressesThroughClientUserClientAdminAndSuperAdmin() {
        ApprovalLevel l1 = level(1, "Hiring Manager Approval", ApproverType.CLIENT_USER, 11L);
        ApprovalLevel l2 = level(2, "Client Admin Approval", ApproverType.CLIENT_ADMIN, null);
        ApprovalLevel l3 = level(3, "Super Admin Approval", ApproverType.SUPER_ADMIN, null);
        when(levelRepository.findByClientIdAndActiveTrueOrderByLevelOrderAsc(5L)).thenReturn(List.of(l1, l2, l3));

        signIn(clientRecruiterUser);
        var created = service.create(javaDevRequest(true));
        assertEquals("PENDING_APPROVAL", created.status());
        assertEquals(1, created.currentApprovalLevel());
        assertEquals(3, created.totalApprovalLevels());
        assertEquals("PENDING", created.approvals().get(0).status());
        assertEquals("WAITING", created.approvals().get(1).status());
        assertEquals("WAITING", created.approvals().get(2).status());

        // Super Admin cannot jump ahead and approve level 1
        signIn(superAdminUser, "REQUIREMENT_VIEW", "REQUIREMENT_APPROVE");
        assertThrows(ForbiddenOperationException.class,
                () -> service.approve(created.id(), new ApprovalDecisionRequest("Premature")));

        // Level 1: Hiring Manager approves
        signIn(clientRecruiterUser);
        var afterL1 = service.approve(created.id(), new ApprovalDecisionRequest("Tech spec verified"));
        assertEquals("PENDING_APPROVAL", afterL1.status());
        assertEquals(2, afterL1.currentApprovalLevel());
        assertEquals("APPROVED", afterL1.approvals().get(0).status());
        assertEquals("PENDING", afterL1.approvals().get(1).status());

        // Level 2: Client Admin approves
        signIn(clientAdminUser);
        var afterL2 = service.approve(created.id(), new ApprovalDecisionRequest("Budget approved"));
        assertEquals("PENDING_APPROVAL", afterL2.status());
        assertEquals(3, afterL2.currentApprovalLevel());
        assertEquals("APPROVED", afterL2.approvals().get(1).status());
        assertEquals("PENDING", afterL2.approvals().get(2).status());

        // Level 3: Super Admin gives final approval -> OPEN
        signIn(superAdminUser, "REQUIREMENT_VIEW", "REQUIREMENT_APPROVE");
        var afterL3 = service.approve(created.id(), new ApprovalDecisionRequest("Ready for allocation"));
        assertEquals("OPEN", afterL3.status());
        assertTrue(afterL3.eligibleForAllocation());
    }

    @Test
    void rejectionRequiresCommentCancelsWaitingLevelsAndAllowsEditResubmit() {
        ApprovalLevel l1 = level(1, "Client Admin Approval", ApproverType.CLIENT_ADMIN, null);
        ApprovalLevel l2 = level(2, "Super Admin Approval", ApproverType.SUPER_ADMIN, null);
        when(levelRepository.findByClientIdAndActiveTrueOrderByLevelOrderAsc(5L)).thenReturn(List.of(l1, l2));

        signIn(clientRecruiterUser);
        var req = service.create(javaDevRequest(true));

        signIn(clientAdminUser);
        assertEquals("REJECTION_COMMENT_REQUIRED",
                assertThrows(BusinessRuleException.class,
                        () -> service.reject(req.id(), new ApprovalDecisionRequest("no"))).getErrorCode());

        var rejected = service.reject(req.id(), new ApprovalDecisionRequest("Increase budget ceiling to 22 LPA"));
        assertEquals("REJECTED", rejected.status());
        assertEquals("Increase budget ceiling to 22 LPA", rejected.statusReason());
        assertEquals("REJECTED", rejected.approvals().get(0).status());
        assertEquals("CANCELLED", rejected.approvals().get(1).status());

        // Recruiter edits and resubmits -> starts cycle 2
        signIn(clientRecruiterUser);
        var updatedReq = new RequirementRequest(
                null, "Senior Java Developer", "Backend Engineering",
                "Build and maintain Java Spring Boot services.", "Code reviews",
                "B.Tech / B.E.", "OCP Java",
                new BigDecimal("4.0"), new BigDecimal("7.0"),
                "Bengaluru", WorkMode.HYBRID, EmploymentType.FULL_TIME,
                new BigDecimal("1500000"), new BigDecimal("2200000"), "INR",
                4, 30, null, null,
                List.of(new RequirementSkillRequest("Java", SkillType.MANDATORY, new BigDecimal("4.0"), ProficiencyLevel.EXPERT)),
                true);
        var resubmitted = service.update(req.id(), updatedReq);
        assertEquals("PENDING_APPROVAL", resubmitted.status());
        assertEquals(2, resubmitted.approvalCycle());
        assertEquals(4, resubmitted.approvals().size()); // 2 from cycle 1 + 2 from cycle 2
    }

    @Test
    void holdReopenCloseLifecycleAndRule5Enforcement() {
        signIn(clientAdminUser);
        var req = service.create(javaDevRequest(true));

        // Cannot hold or reopen unapproved requirement (Rule 5)
        assertEquals("INVALID_STATUS_TRANSITION",
                assertThrows(BusinessRuleException.class,
                        () -> service.hold(req.id(), new RequirementStatusChangeRequest("Pausing"))).getErrorCode());
        assertEquals("INVALID_STATUS_TRANSITION",
                assertThrows(BusinessRuleException.class,
                        () -> service.reopen(req.id(), "Cannot open without approval")).getErrorCode());

        signIn(superAdminUser, "REQUIREMENT_VIEW", "REQUIREMENT_APPROVE", "REQUIREMENT_STATUS");
        service.approve(req.id(), new ApprovalDecisionRequest("Approved"));

        var held = service.hold(req.id(), new RequirementStatusChangeRequest("Hiring freeze for Q4"));
        assertEquals("ON_HOLD", held.status());
        assertFalse(held.eligibleForAllocation());

        var reopened = service.reopen(req.id(), "Freeze lifted");
        assertEquals("OPEN", reopened.status());
        assertTrue(reopened.eligibleForAllocation());

        var closed = service.close(req.id(), new RequirementStatusChangeRequest("All 3 positions filled"));
        assertEquals("CLOSED", closed.status());
        assertNotNull(closed.closedAt());

        var reopenedFromClosed = service.reopen(req.id(), "Additional headcount approved");
        assertEquals("OPEN", reopenedFromClosed.status());
        assertNull(reopenedFromClosed.closedAt());
    }

    @Test
    void vendorCanOnlyViewAllocatedPostApprovalRequirements() {
        signIn(clientAdminUser);
        var req = service.create(javaDevRequest(true));
        signIn(superAdminUser, "REQUIREMENT_VIEW", "REQUIREMENT_APPROVE");
        service.approve(req.id(), new ApprovalDecisionRequest("Approved"));

        // Unallocated vendor is denied
        signIn(vendorUser, "REQUIREMENT_VIEW_ALLOCATED");
        when(allocationChecker.isAllocatedToVendor(req.id(), 20L)).thenReturn(false);
        assertThrows(ForbiddenOperationException.class, () -> service.get(req.id()));

        // Allocated vendor can view OPEN requirement
        when(allocationChecker.isAllocatedToVendor(req.id(), 20L)).thenReturn(true);
        when(allocationChecker.allocatedRequirementIdsForVendor(20L)).thenReturn(Set.of(req.id()));
        var viewed = service.get(req.id());
        assertEquals("Java Developer", viewed.title());
        assertFalse(viewed.canEdit());
        assertFalse(viewed.canApproveCurrentLevel());
        assertFalse(viewed.canHold());
    }
}
