package com.example.potla_vms.requirement.repository;

import java.util.Arrays;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.potla_vms.requirement.entity.RequirementSkill;

public interface RequirementSkillRepository extends JpaRepository<RequirementSkill, Long> {

    List<RequirementSkill> findByRequirement_IdOrderBySkillTypeAscIdAsc(Long requirementId);

    List<RequirementSkill> findByRequirement_IdInOrderBySkillTypeAscIdAsc(List<Long> requirementIds);

    void deleteByRequirement_Id(Long requirementId);

    Arrays findByRequirement_Id(Long requirementId);
}
