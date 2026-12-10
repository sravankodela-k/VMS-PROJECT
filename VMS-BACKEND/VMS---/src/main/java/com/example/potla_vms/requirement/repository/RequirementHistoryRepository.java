package com.example.potla_vms.requirement.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.potla_vms.requirement.entity.RequirementHistory;

public interface RequirementHistoryRepository extends JpaRepository<RequirementHistory, Long> {

    List<RequirementHistory> findByRequirement_IdOrderByCreatedAtDescIdDesc(Long requirementId);
}
