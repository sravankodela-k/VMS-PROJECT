package com.example.potla_vms.requirement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.client.repository.ClientRepository;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.DuplicateResourceException;
import com.example.potla_vms.common.masterdata.MasterData;
import com.example.potla_vms.common.masterdata.MasterDataRepository;
import com.example.potla_vms.common.masterdata.MasterDataRequest;
import com.example.potla_vms.common.masterdata.MasterDataServiceImpl;
import com.example.potla_vms.common.security.AuthenticatedUser;
import com.example.potla_vms.requirement.dto.ApprovalLevelItemRequest;
import com.example.potla_vms.requirement.dto.ApprovalWorkflowRequest;
import com.example.potla_vms.requirement.entity.ApprovalLevel;
import com.example.potla_vms.requirement.entity.ApproverType;
import com.example.potla_vms.requirement.repository.ApprovalLevelRepository;
import com.example.potla_vms.requirement.service.impl.ApprovalLevelServiceImpl;
import com.example.potla_vms.support.TestFixtures;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ApprovalLevelAndMasterDataServiceTest {

    @Mock ApprovalLevelRepository levelRepository;
    @Mock ClientRepository clientRepository;
    @Mock UserRepository userRepository;
    @Mock AuditLogService audit;
    @Mock MasterDataRepository masterDataRepository;

    private ApprovalLevelServiceImpl approvalService;
    private MasterDataServiceImpl masterDataService;

    @BeforeEach
    void setUp() {
        approvalService = new ApprovalLevelServiceImpl(levelRepository, clientRepository, userRepository, audit);
        masterDataService = new MasterDataServiceImpl(masterDataRepository);
        when(levelRepository.save(any())).thenAnswer(inv -> {
            ApprovalLevel l = inv.getArgument(0);
            if (l.getId() == null) ReflectionTestUtils.setField(l, "id", 1L);
            return l;
        });
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void savesMultiLevelClientWorkflowAndValidatesApproverUsers() {
        when(clientRepository.existsById(5L)).thenReturn(true);
        User clientUser = TestFixtures.user(15L, "lead@acme.test", TestFixtures.role(4, RoleNames.CLIENT, true), "x");
        clientUser.setClientId(5L);
        when(userRepository.findByIdAndClientId(15L, 5L)).thenReturn(Optional.of(clientUser));
        when(userRepository.findAllById(any())).thenReturn(List.of(clientUser));

        var saved = approvalService.saveWorkflow(new ApprovalWorkflowRequest(5L, List.of(
                new ApprovalLevelItemRequest(1, "Tech Lead Review", ApproverType.CLIENT_USER, 15L),
                new ApprovalLevelItemRequest(2, "Client Admin Sign-off", ApproverType.CLIENT_ADMIN, null),
                new ApprovalLevelItemRequest(3, "Super Admin Approval", ApproverType.SUPER_ADMIN, null))));

        assertEquals(3, saved.size());
        assertEquals("CLIENT_USER", saved.get(0).approverType());
        assertEquals(15L, saved.get(0).approverUserId());
        assertEquals("SUPER_ADMIN", saved.get(2).approverType());
        verify(levelRepository).deleteByClientId(5L);
    }

    @Test
    void rejectsClientUserOnPlatformDefaultWorkflow() {
        assertEquals("CLIENT_REQUIRED_FOR_USER_APPROVER", assertThrows(BusinessRuleException.class,
                () -> approvalService.saveWorkflow(new ApprovalWorkflowRequest(null, List.of(
                        new ApprovalLevelItemRequest(1, "Named user", ApproverType.CLIENT_USER, 15L))))).getErrorCode());
    }

    @Test
    void effectiveWorkflowFallsBackToPlatformDefault() {
        var principal = new AuthenticatedUser(10L, "owner@acme.test", "Olivia", "CLIENT", "s1");
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, List.of()));
        User owner = TestFixtures.user(10L, "owner@acme.test", TestFixtures.role(4, RoleNames.CLIENT, true), "x");
        owner.setClientId(5L);
        when(userRepository.findById(10L)).thenReturn(Optional.of(owner));

        ApprovalLevel def = new ApprovalLevel();
        ReflectionTestUtils.setField(def, "id", 1L);
        def.setLevelOrder(1);
        def.setLevelName("Super Admin Approval");
        def.setApproverType(ApproverType.SUPER_ADMIN);
        when(levelRepository.findByClientIdAndActiveTrueOrderByLevelOrderAsc(5L)).thenReturn(List.of());
        when(levelRepository.findByClientIdIsNullAndActiveTrueOrderByLevelOrderAsc()).thenReturn(List.of(def));

        var effective = approvalService.effectiveForClient(null);
        assertEquals(1, effective.size());
        assertEquals("SUPER_ADMIN", effective.get(0).approverType());
    }

    @Test
    void masterDataCreatesNormalizesAndPreventsDuplicates() {
        when(masterDataRepository.existsByCategoryIgnoreCaseAndCodeIgnoreCase("SKILL", "GOLANG")).thenReturn(false);
        when(masterDataRepository.save(any())).thenAnswer(inv -> {
            MasterData m = inv.getArgument(0);
            ReflectionTestUtils.setField(m, "id", 50L);
            return m;
        });

        var created = masterDataService.create(new MasterDataRequest("skill", "golang", "Go (Golang)", "Systems language", 20, true));
        assertEquals("SKILL", created.category());
        assertEquals("GOLANG", created.code());
        assertTrue(created.active());

        when(masterDataRepository.existsByCategoryIgnoreCaseAndCodeIgnoreCase("SKILL", "GOLANG")).thenReturn(true);
        assertThrows(DuplicateResourceException.class,
                () -> masterDataService.create(new MasterDataRequest("SKILL", "GOLANG", "Go", null, 20, true)));
    }
}
