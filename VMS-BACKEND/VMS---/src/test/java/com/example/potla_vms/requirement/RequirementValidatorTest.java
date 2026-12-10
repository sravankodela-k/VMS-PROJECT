package com.example.potla_vms.requirement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.example.potla_vms.common.exception.ValidationException;
import com.example.potla_vms.requirement.dto.RequirementRequest;
import com.example.potla_vms.requirement.dto.RequirementSkillRequest;
import com.example.potla_vms.requirement.entity.EmploymentType;
import com.example.potla_vms.requirement.entity.ProficiencyLevel;
import com.example.potla_vms.requirement.entity.RequirementPriority;
import com.example.potla_vms.requirement.entity.SkillType;
import com.example.potla_vms.requirement.entity.WorkMode;
import com.example.potla_vms.requirement.service.RequirementValidator;

class RequirementValidatorTest {

    private RequirementRequest validRequest() {
        return new RequirementRequest(
                5L,
                "Java Developer",
                "Engineering",
                "Build scalable Spring Boot microservices.",
                "Design REST APIs",
                "B.Tech / B.E.",
                null,
                new BigDecimal("3.0"),
                new BigDecimal("6.0"),
                "Bengaluru",
                WorkMode.HYBRID,
                EmploymentType.FULL_TIME,
                new BigDecimal("1200000"),
                new BigDecimal("2000000"),
                "INR",
                3,
                30,
                RequirementPriority.HIGH,
                null,
                List.of(
                        new RequirementSkillRequest("Java", SkillType.MANDATORY, new BigDecimal("3.0"), ProficiencyLevel.ADVANCED),
                        new RequirementSkillRequest("Docker", SkillType.OPTIONAL, null, null)),
                false);
    }

    @Test
    void acceptsValidRequirement() {
        RequirementValidator.validate(validRequest());
    }

    @Test
    void rejectsInvalidBudgetWhereMinExceedsMax() {
        RequirementRequest base = validRequest();
        RequirementRequest invalidBudget = new RequirementRequest(
                base.clientId(), base.title(), base.department(), base.jobDescription(), base.responsibilities(),
                base.educationRequirement(), base.certifications(), base.minExperienceYears(), base.maxExperienceYears(),
                base.location(), base.workMode(), base.employmentType(),
                new BigDecimal("2500000"), new BigDecimal("1500000"), base.currency(),
                base.openings(), base.noticePeriodDays(), base.priority(), base.targetDate(), base.skills(), false);

        ValidationException ex = assertThrows(ValidationException.class, () -> RequirementValidator.validate(invalidBudget));
        assertEquals("VALIDATION_FAILED", ex.getErrorCode());
        assertTrue(ex.getErrors().containsKey("minCtc"));
    }

    @Test
    void rejectsInvalidExperienceZeroOpeningsBlankTitleAndMissingMandatorySkill() {
        RequirementRequest base = validRequest();
        RequirementRequest bad = new RequirementRequest(
                base.clientId(), " ", base.department(), base.jobDescription(), base.responsibilities(),
                base.educationRequirement(), base.certifications(),
                new BigDecimal("8.0"), new BigDecimal("4.0"),
                base.location(), base.workMode(), base.employmentType(),
                base.minCtc(), base.maxCtc(), base.currency(),
                0, base.noticePeriodDays(), base.priority(), base.targetDate(),
                List.of(new RequirementSkillRequest("Docker", SkillType.OPTIONAL, null, null)),
                false);

        ValidationException ex = assertThrows(ValidationException.class, () -> RequirementValidator.validate(bad));
        assertTrue(ex.getErrors().containsKey("title"));
        assertTrue(ex.getErrors().containsKey("openings"));
        assertTrue(ex.getErrors().containsKey("minExperienceYears"));
        assertTrue(ex.getErrors().containsKey("skills"));
    }
}
