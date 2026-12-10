package com.example.potla_vms.requirement.dto;

import java.math.BigDecimal;

import com.example.potla_vms.requirement.entity.ProficiencyLevel;
import com.example.potla_vms.requirement.entity.SkillType;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RequirementSkillRequest(
        @NotBlank(message = "Skill name is required") @Size(max = 100) String skillName,
        @NotNull(message = "Skill type (MANDATORY or OPTIONAL) is required") SkillType skillType,
        @DecimalMin(value = "0.0", message = "Skill years cannot be negative") BigDecimal minYears,
        ProficiencyLevel proficiencyLevel) {
}
