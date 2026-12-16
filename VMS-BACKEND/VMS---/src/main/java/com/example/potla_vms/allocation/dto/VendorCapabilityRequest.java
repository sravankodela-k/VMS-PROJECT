package com.example.potla_vms.allocation.dto;

import java.util.List;

import jakarta.validation.constraints.Size;

/** Replaces the skills and locations a vendor is configured to serve. */
public record VendorCapabilityRequest(
        @Size(max = 60, message = "At most 60 skills") List<String> skills,
        @Size(max = 30, message = "At most 30 locations") List<String> locations) {
}
