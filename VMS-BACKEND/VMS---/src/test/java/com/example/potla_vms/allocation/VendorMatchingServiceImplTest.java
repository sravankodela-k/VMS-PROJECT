package com.example.potla_vms.allocation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.potla_vms.allocation.dto.VendorSuggestionResponse;
import com.example.potla_vms.allocation.entity.Allocation;
import com.example.potla_vms.allocation.entity.AllocationRule;
import com.example.potla_vms.allocation.entity.AllocationStatus;
import com.example.potla_vms.allocation.entity.CapabilityType;
import com.example.potla_vms.allocation.entity.VendorCapability;
import com.example.potla_vms.allocation.repository.AllocationRepository;
import com.example.potla_vms.allocation.repository.VendorCapabilityRepository;
import com.example.potla_vms.allocation.service.AllocationAccess;
import com.example.potla_vms.allocation.service.AllocationRuleService;
import com.example.potla_vms.allocation.service.VendorPerformanceProvider;
import com.example.potla_vms.allocation.service.impl.VendorMatchingServiceImpl;
import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.client.entity.ClientStatus;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.requirement.entity.Requirement;
import com.example.potla_vms.requirement.entity.RequirementSkill;
import com.example.potla_vms.requirement.entity.RequirementStatus;
import com.example.potla_vms.requirement.entity.SkillType;
import com.example.potla_vms.requirement.entity.WorkMode;
import com.example.potla_vms.requirement.repository.RequirementRepository;
import com.example.potla_vms.requirement.repository.RequirementSkillRepository;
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
class VendorMatchingServiceImplTest {

    @Mock RequirementRepository requirementRepository;
    @Mock RequirementSkillRepository skillRepository;
    @Mock VendorRepository vendorRepository;
    @Mock VendorCapabilityRepository capabilityRepository;
    @Mock AllocationRepository allocationRepository;
    @Mock VendorPerformanceProvider performanceProvider;
    @Mock AllocationRuleService rules;
    @Mock UserRepository userRepository;
    @Mock VendorUserRepository vendorUserRepository;

    private VendorMatchingServiceImpl service;
    private AllocationRule rule;
    private Requirement requirement;
    private Vendor gold;
    private Vendor bronze;
    private Vendor silver;
    private User admin;
    private final List<VendorCapability> capabilities = new ArrayList<>();

    @BeforeEach
    void setUp() {
        service = new VendorMatchingServiceImpl(requirementRepository, skillRepository, vendorRepository,
                capabilityRepository, allocationRepository, performanceProvider, rules,
                new AllocationAccess(userRepository, vendorUserRepository));

        rule = AllocationFixtures.defaultRule();          // weights 50/20/15/15, minimum score 50
        when(rules.currentRule()).thenReturn(rule);

        requirement = AllocationFixtures.requirement(500L, ClientFixtures.client(5L, ClientStatus.APPROVED),
                RequirementStatus.OPEN);
        when(requirementRepository.findById(500L)).thenReturn(Optional.of(requirement));
        when(skillRepository.findByRequirement_IdOrderBySkillTypeAscIdAsc(500L)).thenReturn(List.of(
                skill("Java", SkillType.MANDATORY), skill("Spring Boot", SkillType.MANDATORY),
                skill("React", SkillType.OPTIONAL)));

        gold = vendor(201L, "Alpha Staffing", "Bengaluru", VendorTier.GOLD);
        bronze = vendor(202L, "Bravo Talent", "Pune", VendorTier.BRONZE);
        silver = vendor(203L, "Charlie Consulting", "Bengaluru", VendorTier.SILVER);
        when(vendorRepository.findAll(ArgumentMatchers.<Specification<Vendor>>any())).thenReturn(List.of(bronze, silver, gold));

        capability(gold, CapabilityType.SKILL, "Java");
        capability(gold, CapabilityType.SKILL, "spring boot");          // case-insensitive
        capability(gold, CapabilityType.LOCATION, "Bengaluru");
        capability(silver, CapabilityType.SKILL, "Java");
        when(capabilityRepository.findByVendor_IdIn(anyCollection())).thenAnswer(inv -> capabilities);

        when(performanceProvider.scores(anyCollection())).thenReturn(Map.of(201L, 90, 202L, 70, 203L, 60));
        when(allocationRepository.countByVendorAndStatusIn(anyCollection(), anyCollection())).thenReturn(List.of());
        when(allocationRepository.findByRequirement_Id(500L)).thenReturn(List.of());

        admin = TestFixtures.user(2L, "admin@vms.test", TestFixtures.role(2, RoleNames.ADMIN, true), "x");
        when(userRepository.findById(2L)).thenReturn(Optional.of(admin));
        AllocationFixtures.authenticate(admin, "ALLOCATION_CREATE");
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private static RequirementSkill skill(String name, SkillType type) {
        RequirementSkill s = new RequirementSkill();
        s.setSkillName(name);
        s.setSkillType(type);
        return s;
    }

    private static Vendor vendor(long id, String name, String city, VendorTier tier) {
        Vendor v = VendorFixtures.vendor(id, VendorStatus.APPROVED);
        v.setAgencyName(name);
        v.setCity(city);
        v.setTier(tier);
        return v;
    }

    private void capability(Vendor vendor, CapabilityType type, String value) {
        VendorCapability c = new VendorCapability();
        c.setVendor(vendor);
        c.setCapabilityType(type);
        c.setCapabilityValue(value);
        capabilities.add(c);
    }

    private VendorSuggestionResponse find(List<VendorSuggestionResponse> list, long vendorId) {
        return list.stream().filter(s -> s.vendorId() == vendorId).findFirst().orElseThrow();
    }

    @Test
    void scoresSkillsLocationTierAndPerformanceWithTheRuleWeights() {
        List<VendorSuggestionResponse> all = service.suggestForRequirement(500L, true);

        VendorSuggestionResponse g = find(all, 201L);
        assertEquals(80, g.skillScore());               // both mandatory (2+2) of 5 weight
        assertEquals(100, g.locationScore());           // configured Bengaluru
        assertEquals("CONFIGURED", g.locationMatch());
        assertEquals(100, g.tierScore());
        assertEquals(90, g.performanceScore());
        assertEquals(89, g.matchScore());               // (50*80 + 20*100 + 15*100 + 15*90) / 100 = 88.5
        assertTrue(g.eligible());
        assertEquals(List.of("Java", "Spring Boot"), g.matchedSkills());
        assertTrue(g.missingMandatorySkills().isEmpty());
    }

    @Test
    void missingMandatorySkillsAreListedAndLowerTheScore() {
        VendorSuggestionResponse s = find(service.suggestForRequirement(500L, true), 203L);

        assertEquals(40, s.skillScore());               // Java only: 2 of 5
        assertEquals(80, s.locationScore());            // headquarters in Bengaluru
        assertEquals("HEADQUARTERS", s.locationMatch());
        assertEquals(70, s.tierScore());
        assertEquals(56, s.matchScore());               // (2000 + 1600 + 1050 + 900) / 100 = 55.5
        assertEquals(List.of("Spring Boot"), s.missingMandatorySkills());
        assertTrue(s.eligible());
    }

    @Test
    void vendorWithoutMatchingSkillsOrLocationIsIneligibleWithReasons() {
        VendorSuggestionResponse s = find(service.suggestForRequirement(500L, true), 202L);

        assertEquals(0, s.skillScore());
        assertEquals(0, s.locationScore());
        assertEquals("NONE", s.locationMatch());
        assertEquals(17, s.matchScore());
        assertFalse(s.eligible());
        assertTrue(s.ineligibleReasons().stream().anyMatch(r -> r.contains("below the minimum 50")));
        assertTrue(s.ineligibleReasons().stream().anyMatch(r -> r.contains("No configured skill matches")));
    }

    @Test
    void resultsAreRankedBestFirstAndEligibleOnlyByDefault() {
        List<VendorSuggestionResponse> all = service.suggestForRequirement(500L, true);
        assertEquals(List.of(201L, 203L, 202L), all.stream().map(VendorSuggestionResponse::vendorId).toList());

        List<VendorSuggestionResponse> eligible = service.suggestForRequirement(500L, false);
        assertEquals(List.of(201L, 203L), eligible.stream().map(VendorSuggestionResponse::vendorId).toList());
    }

    @Test
    void minimumTierAndPerformanceThresholdsMakeVendorsIneligible() {
        rule.setMinTier(VendorTier.GOLD);
        rule.setMinPerformanceScore(65);

        VendorSuggestionResponse s = find(service.suggestForRequirement(500L, true), 203L);   // silver, performance 60

        assertFalse(s.eligible());
        assertTrue(s.ineligibleReasons().stream().anyMatch(r -> r.contains("tier is below")));
        assertTrue(s.ineligibleReasons().stream().anyMatch(r -> r.contains("Performance 60")));
    }

    @Test
    void remoteWorkMatchesEveryVendorLocation() {
        requirement.setWorkMode(WorkMode.REMOTE);

        VendorSuggestionResponse s = find(service.suggestForRequirement(500L, true), 202L);

        assertEquals(100, s.locationScore());
        assertEquals("REMOTE", s.locationMatch());
    }

    @Test
    void requirementWithoutSkillsScoresEveryVendorFullOnSkills() {
        when(skillRepository.findByRequirement_IdOrderBySkillTypeAscIdAsc(500L)).thenReturn(List.of());

        VendorSuggestionResponse s = find(service.suggestForRequirement(500L, true), 202L);

        assertEquals(100, s.skillScore());
        assertTrue(s.ineligibleReasons().stream().noneMatch(r -> r.contains("skill")));
    }

    @Test
    void existingAllocationStatusAndWorkloadAreReported() {
        Allocation live = AllocationFixtures.allocation(900L, requirement, gold, AllocationStatus.ACCEPTED);
        Allocation old = AllocationFixtures.allocation(901L, requirement, gold, AllocationStatus.DECLINED);
        when(allocationRepository.findByRequirement_Id(500L)).thenReturn(List.of(old, live));
        when(allocationRepository.countByVendorAndStatusIn(anyCollection(), anyCollection()))
                .thenReturn(List.<Object[]>of(new Object[] {201L, 3L}));

        VendorSuggestionResponse s = find(service.suggestForRequirement(500L, true), 201L);

        assertEquals("ACCEPTED", s.existingAllocationStatus());   // the live one wins over history
        assertEquals(3, s.activeAllocations());
    }

    @Test
    void manualOverrideCanStillScoreASingleVendor() {
        VendorSuggestionResponse s = service.scoreVendor(requirement, bronze);

        assertEquals(202L, s.vendorId());
        assertFalse(s.eligible());
    }

    @Test
    void onlyStaffWithTheCreatePermissionSeeSuggestions() {
        AllocationFixtures.authenticate(admin, "ALLOCATION_VIEW");
        assertThrows(ForbiddenOperationException.class, () -> service.suggestForRequirement(500L, false));

        User vendorUser = TestFixtures.user(30L, "vik@tb.test", TestFixtures.role(3, RoleNames.VENDOR, true), "x");
        when(userRepository.findById(30L)).thenReturn(Optional.of(vendorUser));
        AllocationFixtures.authenticate(vendorUser, "ALLOCATION_CREATE");
        assertThrows(ForbiddenOperationException.class, () -> service.suggestForRequirement(500L, false));
    }
}
