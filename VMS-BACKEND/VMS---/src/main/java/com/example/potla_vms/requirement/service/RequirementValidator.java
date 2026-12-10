package com.example.potla_vms.requirement.service;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.example.potla_vms.common.exception.ValidationException;
import com.example.potla_vms.requirement.dto.RequirementRequest;
import com.example.potla_vms.requirement.dto.RequirementSkillRequest;
import com.example.potla_vms.requirement.entity.SkillType;

/** Field and cross-field validation for hiring requirements. */
public final class RequirementValidator {

    private RequirementValidator() {
    }

    public static void validate(RequirementRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();

        if (req == null) {
            errors.put("request", "Requirement details are required.");
            throw new ValidationException("Validation failed. Please correct the highlighted fields.", errors);
        }

        if (req.title() == null || req.title().isBlank()) {
            errors.put("title", "Title is required");
        } else if (req.title().trim().length() > 200) {
            errors.put("title", "Title must be at most 200 characters");
        }

        if (req.jobDescription() == null || req.jobDescription().isBlank()) {
            errors.put("jobDescription", "Job description is required");
        }

        if (req.location() == null || req.location().isBlank()) {
            errors.put("location", "Location is required");
        }

        if (req.workMode() == null) {
            errors.put("workMode", "Work mode is required");
        }

        if (req.employmentType() == null) {
            errors.put("employmentType", "Employment type is required");
        }

        if (req.openings() == null || req.openings() <= 0) {
            errors.put("openings", "Openings must be greater than zero");
        }

        if (req.minExperienceYears() == null) {
            errors.put("minExperienceYears", "Minimum experience is required");
        } else if (req.minExperienceYears().compareTo(BigDecimal.ZERO) < 0) {
            errors.put("minExperienceYears", "Minimum experience cannot be negative");
        }

        if (req.maxExperienceYears() == null) {
            errors.put("maxExperienceYears", "Maximum experience is required");
        } else if (req.maxExperienceYears().compareTo(BigDecimal.ZERO) < 0) {
            errors.put("maxExperienceYears", "Maximum experience cannot be negative");
        }

        if (req.minExperienceYears() != null && req.maxExperienceYears() != null
                && req.minExperienceYears().compareTo(req.maxExperienceYears()) > 0) {
            errors.put("minExperienceYears", "Minimum experience must not be greater than maximum experience");
        }

        if (req.minCtc() == null) {
            errors.put("minCtc", "Minimum budget is required");
        } else if (req.minCtc().compareTo(BigDecimal.ZERO) < 0) {
            errors.put("minCtc", "Minimum budget cannot be negative");
        }

        if (req.maxCtc() == null) {
            errors.put("maxCtc", "Maximum budget is required");
        } else if (req.maxCtc().compareTo(BigDecimal.ZERO) < 0) {
            errors.put("maxCtc", "Maximum budget cannot be negative");
        }

        if (req.minCtc() != null && req.maxCtc() != null
                && req.minCtc().compareTo(req.maxCtc()) > 0) {
            errors.put("minCtc", "Minimum budget must not be greater than maximum budget");
        }

        if (req.noticePeriodDays() == null || req.noticePeriodDays() < 0) {
            errors.put("noticePeriodDays", "Notice period must be 0 or greater");
        }

        if (req.skills() == null || req.skills().isEmpty()) {
            errors.put("skills", "At least one mandatory skill is required");
        } else {
            boolean hasMandatory = false;
            Set<String> seen = new HashSet<>();
            for (RequirementSkillRequest s : req.skills()) {
                if (s.skillName() == null || s.skillName().isBlank()) {
                    errors.put("skills", "Skill name cannot be blank");
                    break;
                }
                String norm = s.skillName().trim().toLowerCase(Locale.ROOT);
                if (!seen.add(norm)) {
                    errors.put("skills", "Duplicate skill: " + s.skillName().trim());
                    break;
                }
                if (s.skillType() == null) {
                    errors.put("skills", "Each skill must be marked MANDATORY or OPTIONAL");
                    break;
                }
                if (s.minYears() != null && s.minYears().compareTo(BigDecimal.ZERO) < 0) {
                    errors.put("skills", "Skill years cannot be negative");
                    break;
                }
                if (s.skillType() == SkillType.MANDATORY) {
                    hasMandatory = true;
                }
            }
            if (!errors.containsKey("skills") && !hasMandatory) {
                errors.put("skills", "At least one mandatory skill must be present");
            }
        }

        if (!errors.isEmpty()) {
            throw new ValidationException("Validation failed. Please correct the highlighted fields.", errors);
        }
    }
}
