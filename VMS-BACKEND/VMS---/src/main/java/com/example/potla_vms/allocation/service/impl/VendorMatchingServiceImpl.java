package com.example.potla_vms.allocation.service.impl;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.allocation.dto.VendorSuggestionResponse;
import com.example.potla_vms.allocation.entity.Allocation;
import com.example.potla_vms.allocation.entity.AllocationRule;
import com.example.potla_vms.allocation.entity.AllocationStatus;
import com.example.potla_vms.allocation.entity.CapabilityType;
import com.example.potla_vms.allocation.entity.VendorCapability;
import com.example.potla_vms.allocation.repository.AllocationRepository;
import com.example.potla_vms.allocation.repository.VendorCapabilityRepository;
import com.example.potla_vms.allocation.service.AllocationAccess;
import com.example.potla_vms.allocation.service.AllocationActor;
import com.example.potla_vms.allocation.service.AllocationRuleService;
import com.example.potla_vms.allocation.service.VendorMatchingService;
import com.example.potla_vms.allocation.service.VendorPerformanceProvider;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.requirement.entity.Requirement;
import com.example.potla_vms.requirement.entity.RequirementSkill;
import com.example.potla_vms.requirement.entity.SkillType;
import com.example.potla_vms.requirement.entity.WorkMode;
import com.example.potla_vms.requirement.repository.RequirementRepository;
import com.example.potla_vms.requirement.repository.RequirementSkillRepository;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorStatus;
import com.example.potla_vms.vendor.entity.VendorTier;
import com.example.potla_vms.vendor.repository.VendorRepository;

/**
 * Scores approved vendors against a requirement:
 * <ul>
 *   <li><b>Skills</b> - share of the requirement's skills the vendor is configured for (mandatory skills count double).</li>
 *   <li><b>Location</b> - 100 configured / remote work, 80 vendor headquarters in the city, otherwise 0.</li>
 *   <li><b>Tier</b> - Gold 100, Silver 70, Bronze 40, unrated 50.</li>
 *   <li><b>Performance</b> - from {@link VendorPerformanceProvider}.</li>
 * </ul>
 * The four scores are combined with the weights of the active allocation rule.
 */
@Service
public class VendorMatchingServiceImpl implements VendorMatchingService {

    private static final Set<AllocationStatus> LIVE = Set.of(AllocationStatus.PENDING, AllocationStatus.ACCEPTED);

    private final RequirementRepository requirementRepository;
    private final RequirementSkillRepository skillRepository;
    private final VendorRepository vendorRepository;
    private final VendorCapabilityRepository capabilityRepository;
    private final AllocationRepository allocationRepository;
    private final VendorPerformanceProvider performanceProvider;
    private final AllocationRuleService rules;
    private final AllocationAccess access;

    public VendorMatchingServiceImpl(RequirementRepository requirementRepository,
                                     RequirementSkillRepository skillRepository, VendorRepository vendorRepository,
                                     VendorCapabilityRepository capabilityRepository,
                                     AllocationRepository allocationRepository,
                                     VendorPerformanceProvider performanceProvider, AllocationRuleService rules,
                                     AllocationAccess access) {
        this.requirementRepository = requirementRepository;
        this.skillRepository = skillRepository;
        this.vendorRepository = vendorRepository;
        this.capabilityRepository = capabilityRepository;
        this.allocationRepository = allocationRepository;
        this.performanceProvider = performanceProvider;
        this.rules = rules;
        this.access = access;
    }

    @Override
    @Transactional(readOnly = true)
    public List<VendorSuggestionResponse> suggestForRequirement(Long requirementId, boolean includeAll) {
        AllocationActor actor = access.currentActor();
        if (!actor.staff()) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "Only VMS staff can see vendor suggestions.");
        }
        access.requireAuthority("ALLOCATION_CREATE");
        Requirement requirement = requirementRepository.findById(requirementId)
                .orElseThrow(() -> new ResourceNotFoundException("REQUIREMENT_NOT_FOUND", "Requirement not found."));
        return rank(requirement, includeAll);
    }

    @Override
    @Transactional(readOnly = true)
    public List<VendorSuggestionResponse> rank(Requirement requirement, boolean includeAll) {
        Specification<Vendor> approved = (root, q, cb) -> cb.equal(root.get("status"), VendorStatus.APPROVED);
        List<VendorSuggestionResponse> all = score(requirement, rules.currentRule(), vendorRepository.findAll(approved));
        return includeAll ? all : all.stream().filter(VendorSuggestionResponse::eligible).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public VendorSuggestionResponse scoreVendor(Requirement requirement, Vendor vendor) {
        return score(requirement, rules.currentRule(), List.of(vendor)).get(0);
    }

    // ------------------------------------------------------------------ scoring

    private List<VendorSuggestionResponse> score(Requirement req, AllocationRule rule, Collection<Vendor> vendors) {
        if (vendors.isEmpty()) {
            return List.of();
        }
        List<Long> vendorIds = vendors.stream().map(Vendor::getId).toList();

        List<RequirementSkill> reqSkills = skillRepository.findByRequirement_IdOrderBySkillTypeAscIdAsc(req.getId());
        Map<String, String> mandatory = new LinkedHashMap<>();
        Map<String, String> optional = new LinkedHashMap<>();
        for (RequirementSkill s : reqSkills) {
            (s.getSkillType() == SkillType.MANDATORY ? mandatory : optional)
                    .putIfAbsent(norm(s.getSkillName()), s.getSkillName());
        }

        Map<Long, Set<String>> skillsByVendor = new HashMap<>();
        Map<Long, Set<String>> locationsByVendor = new HashMap<>();
        for (VendorCapability c : capabilityRepository.findByVendor_IdIn(vendorIds)) {
            Map<Long, Set<String>> target = c.getCapabilityType() == CapabilityType.SKILL ? skillsByVendor : locationsByVendor;
            target.computeIfAbsent(c.getVendor().getId(), k -> new HashSet<>()).add(norm(c.getCapabilityValue()));
        }

        Map<Long, Integer> performance = performanceProvider.scores(vendorIds);

        Map<Long, Long> workload = new HashMap<>();
        for (Object[] row : allocationRepository.countByVendorAndStatusIn(vendorIds, LIVE)) {
            workload.put((Long) row[0], ((Number) row[1]).longValue());
        }

        Map<Long, String> existing = new HashMap<>();
        for (Allocation a : allocationRepository.findByRequirement_Id(req.getId())) {
            Long vid = a.getVendor().getId();
            String current = existing.get(vid);
            if (current == null || (a.getStatus().isLive() && !isLive(current))) {
                existing.put(vid, a.getStatus().name());
            }
        }

        List<VendorSuggestionResponse> out = new ArrayList<>();
        for (Vendor vendor : vendors) {
            out.add(scoreOne(req, rule, vendor, mandatory, optional,
                    skillsByVendor.getOrDefault(vendor.getId(), Set.of()),
                    locationsByVendor.getOrDefault(vendor.getId(), Set.of()),
                    performance.getOrDefault(vendor.getId(), 0),
                    workload.getOrDefault(vendor.getId(), 0L), existing.get(vendor.getId())));
        }
        out.sort(Comparator.comparingInt(VendorSuggestionResponse::matchScore).reversed()
                .thenComparing(VendorSuggestionResponse::agencyName, String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    private VendorSuggestionResponse scoreOne(Requirement req, AllocationRule rule, Vendor vendor,
                                              Map<String, String> mandatory, Map<String, String> optional,
                                              Set<String> vendorSkills, Set<String> vendorLocations,
                                              int performanceScore, long activeAllocations, String existingStatus) {
        // skills: mandatory skills weigh 2, optional 1
        List<String> matched = new ArrayList<>();
        List<String> missingMandatory = new ArrayList<>();
        int totalWeight = 2 * mandatory.size() + optional.size();
        int matchedWeight = 0;
        for (Map.Entry<String, String> e : mandatory.entrySet()) {
            if (vendorSkills.contains(e.getKey())) {
                matched.add(e.getValue());
                matchedWeight += 2;
            } else {
                missingMandatory.add(e.getValue());
            }
        }
        for (Map.Entry<String, String> e : optional.entrySet()) {
            if (vendorSkills.contains(e.getKey())) {
                matched.add(e.getValue());
                matchedWeight += 1;
            }
        }
        int skillScore = totalWeight == 0 ? 100 : (int) Math.round(100.0 * matchedWeight / totalWeight);

        // location
        String reqLocation = norm(req.getLocation());
        String locationMatch;
        int locationScore;
        if (vendorLocations.contains(reqLocation)) {
            locationMatch = "CONFIGURED";
            locationScore = 100;
        } else if (req.getWorkMode() == WorkMode.REMOTE || "remote".equals(reqLocation)) {
            locationMatch = "REMOTE";
            locationScore = 100;
        } else if (vendor.getCity() != null && norm(vendor.getCity()).equals(reqLocation)) {
            locationMatch = "HEADQUARTERS";
            locationScore = 80;
        } else {
            locationMatch = "NONE";
            locationScore = 0;
        }

        int tierScore = tierScore(vendor.getTier());

        int weightSum = rule.getSkillWeight() + rule.getLocationWeight() + rule.getTierWeight() + rule.getPerformanceWeight();
        int total = weightSum <= 0 ? 0 : (int) Math.round(
                (double) (rule.getSkillWeight() * skillScore + rule.getLocationWeight() * locationScore
                        + rule.getTierWeight() * tierScore + rule.getPerformanceWeight() * performanceScore) / weightSum);

        List<String> reasons = new ArrayList<>();
        if (total < rule.getMinMatchScore()) {
            reasons.add("Match score " + total + " is below the minimum " + rule.getMinMatchScore());
        }
        if (rule.getMinTier() != null && tierRank(vendor.getTier()) < tierRank(rule.getMinTier())) {
            reasons.add("Vendor tier is below the minimum (" + rule.getMinTier().name() + ")");
        }
        if (performanceScore < rule.getMinPerformanceScore()) {
            reasons.add("Performance " + performanceScore + " is below the minimum " + rule.getMinPerformanceScore());
        }
        if (rule.isRequireSkillOverlap() && totalWeight > 0 && matched.isEmpty()) {
            reasons.add("No configured skill matches the requirement");
        }

        return new VendorSuggestionResponse(vendor.getId(), vendor.getAgencyName(),
                vendor.getTier() == null ? null : vendor.getTier().name(), vendor.getCity(), vendor.getState(),
                total, skillScore, locationScore, tierScore, performanceScore, matched, missingMandatory,
                locationMatch, reasons.isEmpty(), reasons, activeAllocations, existingStatus);
    }

    static int tierScore(VendorTier tier) {
        if (tier == null) {
            return 50;
        }
        return switch (tier) {
            case GOLD -> 100;
            case SILVER -> 70;
            case BRONZE -> 40;
        };
    }

    /** Unrated vendors rank below Bronze, so any minimum tier excludes them. */
    static int tierRank(VendorTier tier) {
        if (tier == null) {
            return 0;
        }
        return switch (tier) {
            case GOLD -> 3;
            case SILVER -> 2;
            case BRONZE -> 1;
        };
    }

    private static boolean isLive(String statusName) {
        return AllocationStatus.valueOf(statusName).isLive();
    }

    private static String norm(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }
}
