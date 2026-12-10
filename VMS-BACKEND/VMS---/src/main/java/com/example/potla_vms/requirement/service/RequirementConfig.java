package com.example.potla_vms.requirement.service;

import java.util.Set;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RequirementConfig {

    /** Fallback until Member 3's M5 Allocation module provides an implementation backed by `allocations`. */
    @Bean
    @ConditionalOnMissingBean(RequirementAllocationChecker.class)
    public RequirementAllocationChecker defaultRequirementAllocationChecker() {
        return new RequirementAllocationChecker() {
            @Override
            public boolean isAllocatedToVendor(Long requirementId, Long vendorUserId) {
                return false;
            }

            @Override
            public Set<Long> allocatedRequirementIdsForVendor(Long vendorUserId) {
                return Set.of();
            }
        };
    }
}
