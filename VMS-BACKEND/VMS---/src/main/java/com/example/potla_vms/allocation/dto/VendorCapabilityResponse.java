package com.example.potla_vms.allocation.dto;

import java.util.List;

public record VendorCapabilityResponse(Long vendorId, String agencyName, String tier, String status, String city,
                                       String state, List<String> skills, List<String> locations) {
}
