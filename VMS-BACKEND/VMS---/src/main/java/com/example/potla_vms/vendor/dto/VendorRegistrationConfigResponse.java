package com.example.potla_vms.vendor.dto;

import java.util.List;
import java.util.Map;

public record VendorRegistrationConfigResponse(List<String> requiredDocuments, Map<String, String> conditionalDocuments,
                                               List<String> documentTypes, int maxFileSizeMb,
                                               List<String> allowedExtensions, boolean allowResubmission) {
}
