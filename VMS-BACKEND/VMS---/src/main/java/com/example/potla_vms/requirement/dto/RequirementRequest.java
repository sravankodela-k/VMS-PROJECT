package com.example.potla_vms.requirement.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.example.potla_vms.requirement.entity.EmploymentType;
import com.example.potla_vms.requirement.entity.RequirementPriority;
import com.example.potla_vms.requirement.entity.WorkMode;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RequirementRequest(
        Long clientId,
        @NotBlank(message = "Title is required") @Size(max = 200, message = "Title must be at most 200 characters") String title,
        @Size(max = 100) String department,
        @NotBlank(message = "Job description is required") String jobDescription,
        String responsibilities,
        @Size(max = 150) String educationRequirement,
        @Size(max = 300) String certifications,
        @NotNull(message = "Minimum experience is required") @DecimalMin(value = "0.0", message = "Minimum experience cannot be negative") BigDecimal minExperienceYears,
        @NotNull(message = "Maximum experience is required") @DecimalMin(value = "0.0", message = "Maximum experience cannot be negative") BigDecimal maxExperienceYears,
        @NotBlank(message = "Location is required") @Size(max = 150) String location,
        @NotNull(message = "Work mode is required") WorkMode workMode,
        @NotNull(message = "Employment type is required") EmploymentType employmentType,
        @NotNull(message = "Minimum CTC budget is required") @DecimalMin(value = "0.0", message = "Minimum CTC budget cannot be negative") BigDecimal minCtc,
        @NotNull(message = "Maximum CTC budget is required") @DecimalMin(value = "0.0", message = "Maximum CTC budget cannot be negative") BigDecimal maxCtc,
        @Pattern(regexp = "^$|^(INR|USD|EUR|GBP|AED|SGD)$", message = "Currency must be INR, USD, EUR, GBP, AED or SGD") String currency,
        @NotNull(message = "Openings is required") @Min(value = 1, message = "Openings must be greater than zero") Integer openings,
        @NotNull(message = "Notice period is required") @Min(value = 0, message = "Notice period cannot be negative") Integer noticePeriodDays,
        RequirementPriority priority,
        LocalDate targetDate,
        @NotEmpty(message = "At least one mandatory skill is required") @Valid List<RequirementSkillRequest> skills,
        boolean submit) {
}
