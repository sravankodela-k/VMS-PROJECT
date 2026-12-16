package com.example.potla_vms.allocation.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.potla_vms.allocation.entity.AllocationRule;

public interface AllocationRuleRepository extends JpaRepository<AllocationRule, Long> {

    Optional<AllocationRule> findFirstByActiveTrueOrderByIdAsc();
}
