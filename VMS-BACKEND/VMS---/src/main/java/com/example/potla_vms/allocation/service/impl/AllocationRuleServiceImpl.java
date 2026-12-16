package com.example.potla_vms.allocation.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.allocation.dto.AllocationRuleRequest;
import com.example.potla_vms.allocation.dto.AllocationRuleResponse;
import com.example.potla_vms.allocation.dto.VendorCapabilityRequest;
import com.example.potla_vms.allocation.dto.VendorCapabilityResponse;
import com.example.potla_vms.allocation.entity.AllocationRule;
import com.example.potla_vms.allocation.entity.CapabilityType;
import com.example.potla_vms.allocation.entity.ReallocationPolicy;
import com.example.potla_vms.allocation.entity.VendorCapability;
import com.example.potla_vms.allocation.mapper.AllocationMapper;
import com.example.potla_vms.allocation.repository.AllocationRuleRepository;
import com.example.potla_vms.allocation.repository.VendorCapabilityRepository;
import com.example.potla_vms.allocation.service.AllocationAccess;
import com.example.potla_vms.allocation.service.AllocationActor;
import com.example.potla_vms.allocation.service.AllocationRuleService;
import com.example.potla_vms.common.audit.AuditLogService;
import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.ForbiddenOperationException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.security.SecurityUtils;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorStatus;
import com.example.potla_vms.vendor.entity.VendorTier;
import com.example.potla_vms.vendor.repository.VendorRepository;

@Service
public class AllocationRuleServiceImpl implements AllocationRuleService {

    static final String RULE_ENTITY = "ALLOCATION_RULE";
    static final String VENDOR_ENTITY = "VENDOR";

    private final AllocationRuleRepository ruleRepository;
    private final VendorCapabilityRepository capabilityRepository;
    private final VendorRepository vendorRepository;
    private final AllocationAccess access;
    private final AuditLogService audit;

    public AllocationRuleServiceImpl(AllocationRuleRepository ruleRepository,
                                     VendorCapabilityRepository capabilityRepository,
                                     VendorRepository vendorRepository, AllocationAccess access,
                                     AuditLogService audit) {
        this.ruleRepository = ruleRepository;
        this.capabilityRepository = capabilityRepository;
        this.vendorRepository = vendorRepository;
        this.access = access;
        this.audit = audit;
    }

    // ------------------------------------------------------------------ rules

    @Override
    @Transactional(readOnly = true)
    public AllocationRuleResponse getRule() {
        requireStaffViewOrManage();
        return AllocationMapper.toRule(currentRule());
    }

    @Override
    @Transactional
    public AllocationRuleResponse updateRule(AllocationRuleRequest r) {
        requireStaff("ALLOCATION_RULE_MANAGE");
        if (r.skillWeight() + r.locationWeight() + r.tierWeight() + r.performanceWeight() <= 0) {
            throw new BusinessRuleException("INVALID_WEIGHTS", "At least one matching weight must be above zero.");
        }
        AllocationRule rule = ruleRepository.findFirstByActiveTrueOrderByIdAsc().orElseGet(() -> {
            AllocationRule fresh = builtInDefaults();
            fresh.setActive(true);
            return fresh;
        });
        String before = describe(rule);
        rule.setRuleName(r.ruleName().trim());
        rule.setSkillWeight(r.skillWeight());
        rule.setLocationWeight(r.locationWeight());
        rule.setTierWeight(r.tierWeight());
        rule.setPerformanceWeight(r.performanceWeight());
        rule.setMinMatchScore(r.minMatchScore());
        rule.setMinTier(parseTier(r.minTier()));
        rule.setMinPerformanceScore(r.minPerformanceScore());
        rule.setRequireSkillOverlap(r.requireSkillOverlap());
        rule.setDefaultResponseHours(r.defaultResponseHours());
        rule.setDefaultSlaHours(r.defaultSlaHours());
        rule.setDefaultSubmissionCap(r.defaultSubmissionCap());
        rule.setMaxVendorsPerRequirement(r.maxVendorsPerRequirement());
        rule.setReallocationPolicy(parsePolicy(r.reallocationPolicy()));
        rule.setMaxAutoReallocations(r.maxAutoReallocations());
        AllocationRule saved = ruleRepository.save(rule);
        audit.record(RULE_ENTITY, saved.getId(), "RULES_UPDATED", before, describe(saved), null);
        return AllocationMapper.toRule(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public AllocationRule currentRule() {
        return ruleRepository.findFirstByActiveTrueOrderByIdAsc().orElseGet(AllocationRuleServiceImpl::builtInDefaults);
    }

    static AllocationRule builtInDefaults() {
        AllocationRule rule = new AllocationRule();
        rule.setRuleName("Built-in defaults");
        return rule; // field initialisers carry the default weights, thresholds and policy
    }

    // ------------------------------------------------------------------ vendor capabilities

    @Override
    @Transactional(readOnly = true)
    public List<VendorCapabilityResponse> listVendorCapabilities() {
        requireStaffViewOrManage();
        Specification<Vendor> approved = (root, q, cb) -> cb.equal(root.get("status"), VendorStatus.APPROVED);
        List<Vendor> vendors = vendorRepository.findAll(approved).stream()
                .sorted((a, b) -> a.getAgencyName().compareToIgnoreCase(b.getAgencyName())).toList();
        if (vendors.isEmpty()) {
            return List.of();
        }
        List<Long> ids = vendors.stream().map(Vendor::getId).toList();
        Map<Long, List<VendorCapability>> byVendor = new HashMap<>();
        for (VendorCapability c : capabilityRepository.findByVendor_IdIn(ids)) {
            byVendor.computeIfAbsent(c.getVendor().getId(), k -> new ArrayList<>()).add(c);
        }
        return vendors.stream().map(v -> toCapabilityResponse(v, byVendor.getOrDefault(v.getId(), List.of()))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public VendorCapabilityResponse getCapabilities(Long vendorId) {
        requireStaffViewOrManage();
        Vendor vendor = findVendor(vendorId);
        return toCapabilityResponse(vendor, capabilityRepository.findByVendor_IdOrderByCapabilityTypeAscCapabilityValueAsc(vendorId));
    }

    @Override
    @Transactional
    public VendorCapabilityResponse updateCapabilities(Long vendorId, VendorCapabilityRequest request) {
        requireStaff("ALLOCATION_RULE_MANAGE");
        Vendor vendor = findVendor(vendorId);
        List<String> skills = clean(request.skills(), "skill");
        List<String> locations = clean(request.locations(), "location");

        capabilityRepository.deleteAllByVendorId(vendorId);
        List<VendorCapability> saved = new ArrayList<>();
        for (String skill : skills) {
            saved.add(capability(vendor, CapabilityType.SKILL, skill));
        }
        for (String location : locations) {
            saved.add(capability(vendor, CapabilityType.LOCATION, location));
        }
        List<VendorCapability> stored = capabilityRepository.saveAll(saved);
        audit.record(VENDOR_ENTITY, vendorId, "ALLOCATION_CAPABILITIES_UPDATED", null,
                "skills=" + skills + "; locations=" + locations, null);
        return toCapabilityResponse(vendor, stored);
    }

    // ------------------------------------------------------------------ helpers

    private VendorCapability capability(Vendor vendor, CapabilityType type, String value) {
        VendorCapability c = new VendorCapability();
        c.setVendor(vendor);
        c.setCapabilityType(type);
        c.setCapabilityValue(value);
        return c;
    }

    private static VendorCapabilityResponse toCapabilityResponse(Vendor v, List<VendorCapability> caps) {
        List<String> skills = new ArrayList<>();
        List<String> locations = new ArrayList<>();
        for (VendorCapability c : caps) {
            (c.getCapabilityType() == CapabilityType.SKILL ? skills : locations).add(c.getCapabilityValue());
        }
        return new VendorCapabilityResponse(v.getId(), v.getAgencyName(),
                v.getTier() == null ? null : v.getTier().name(), v.getStatus().name(), v.getCity(), v.getState(),
                skills, locations);
    }

    /** Trims, drops blanks and removes case-insensitive duplicates while keeping the first spelling. */
    static List<String> clean(List<String> raw, String what) {
        Map<String, String> unique = new LinkedHashMap<>();
        if (raw != null) {
            for (String item : raw) {
                if (item == null || item.isBlank()) {
                    continue;
                }
                String value = item.trim();
                if (value.length() > 100) {
                    throw new BusinessRuleException("INVALID_CAPABILITY", "A " + what + " can be at most 100 characters.");
                }
                unique.putIfAbsent(value.toLowerCase(Locale.ROOT), value);
            }
        }
        return new ArrayList<>(unique.values());
    }

    private Vendor findVendor(Long vendorId) {
        return vendorRepository.findById(vendorId)
                .orElseThrow(() -> new ResourceNotFoundException("VENDOR_NOT_FOUND", "Vendor not found."));
    }

    private void requireStaff(String authority) {
        AllocationActor actor = access.currentActor();
        if (!actor.staff()) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "Only VMS staff can manage allocation rules.");
        }
        access.requireAuthority(authority);
    }

    private void requireStaffViewOrManage() {
        AllocationActor actor = access.currentActor();
        if (!actor.staff()) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "Only VMS staff can view allocation rules.");
        }
        if (!SecurityUtils.hasAuthority("ALLOCATION_VIEW") && !SecurityUtils.hasAuthority("ALLOCATION_RULE_MANAGE")) {
            throw new ForbiddenOperationException("ACCESS_DENIED", "You do not have permission to perform this action.");
        }
    }

    private static VendorTier parseTier(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return VendorTier.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException("INVALID_MIN_TIER", "Minimum tier must be GOLD, SILVER or BRONZE.");
        }
    }

    private static ReallocationPolicy parsePolicy(String raw) {
        try {
            return ReallocationPolicy.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException("INVALID_REALLOCATION_POLICY", "Reallocation policy must be MANUAL or AUTO.");
        }
    }

    private static String describe(AllocationRule r) {
        return "weights(skill=" + r.getSkillWeight() + ",location=" + r.getLocationWeight() + ",tier="
                + r.getTierWeight() + ",performance=" + r.getPerformanceWeight() + ") minScore=" + r.getMinMatchScore()
                + " minTier=" + r.getMinTier() + " minPerformance=" + r.getMinPerformanceScore()
                + " skillOverlap=" + r.isRequireSkillOverlap() + " response=" + r.getDefaultResponseHours()
                + "h sla=" + r.getDefaultSlaHours() + "h cap=" + r.getDefaultSubmissionCap() + " maxVendors="
                + r.getMaxVendorsPerRequirement() + " policy=" + r.getReallocationPolicy()
                + " maxAuto=" + r.getMaxAutoReallocations();
    }
}
