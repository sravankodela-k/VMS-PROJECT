package com.example.potla_vms.requirement.dto;

import java.math.BigDecimal;

public record RequirementSkillResponse(Long id, String skillName, String skillType, BigDecimal minYears,
                                       String proficiencyLevel) {
}
