package com.example.potla_vms.support;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.example.potla_vms.allocation.config.AllocationSettings;
import com.example.potla_vms.allocation.entity.Allocation;
import com.example.potla_vms.allocation.entity.AllocationRule;
import com.example.potla_vms.allocation.entity.AllocationStatus;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.common.security.AuthenticatedUser;
import com.example.potla_vms.requirement.entity.Requirement;
import com.example.potla_vms.requirement.entity.RequirementStatus;
import com.example.potla_vms.requirement.entity.WorkMode;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorUser;

/** Shared builders for the Module 5 (vendor allocation) tests. */
public final class AllocationFixtures {

    private AllocationFixtures() {
    }

    public static AllocationSettings settings() {
        return new AllocationSettings(true, 60000, 100, 2, 70, 3);
    }

    public static AllocationRule defaultRule() {
        AllocationRule rule = new AllocationRule();
        ReflectionTestUtils.setField(rule, "id", 1L);
        rule.setRuleName("Default");
        return rule;
    }

    public static Requirement requirement(long id, Client client, RequirementStatus status) {
        Requirement r = new Requirement();
        ReflectionTestUtils.setField(r, "id", id);
        r.setRequirementCode("REQ-2026-" + String.format("%05d", id));
        r.setClient(client);
        r.setTitle("Java Developer");
        r.setLocation("Bengaluru");
        r.setWorkMode(WorkMode.HYBRID);
        r.setOpenings(3);
        r.setFilledOpenings(0);
        r.setStatus(status);
        return r;
    }

    /** A pending allocation with a 24h response window, 72h SLA, cap 10 and a deadline 10 days away. */
    public static Allocation allocation(long id, Requirement requirement, Vendor vendor, AllocationStatus status) {
        Allocation a = new Allocation();
        ReflectionTestUtils.setField(a, "id", id);
        a.setRequirement(requirement);
        a.setVendor(vendor);
        a.setStatus(status);
        a.setSubmissionDeadline(LocalDate.now().plusDays(10));
        a.setResponseDeadline(Instant.now().plus(Duration.ofHours(24)));
        a.setSlaHours(72);
        a.setSubmissionCap(10);
        a.setSubmissionsCount(0);
        a.setAllocatedAt(Instant.now().minus(Duration.ofHours(1)));
        a.setStatusChangedAt(Instant.now().minus(Duration.ofHours(1)));
        return a;
    }

    public static VendorUser vendorUser(Vendor vendor, User user) {
        VendorUser vu = new VendorUser();
        vu.setVendor(vendor);
        vu.setUser(user);
        return vu;
    }

    /** Puts the user into the SecurityContext with exactly the given authorities. Clear it in @AfterEach. */
    public static void authenticate(User user, String... authorities) {
        AuthenticatedUser principal = new AuthenticatedUser(user.getId(), user.getEmail(), user.getFullName(),
                user.getRole().getName(), "session-" + user.getId());
        List<SimpleGrantedAuthority> granted = new ArrayList<>();
        for (String authority : authorities) {
            granted.add(new SimpleGrantedAuthority(authority));
        }
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, granted));
    }
}
