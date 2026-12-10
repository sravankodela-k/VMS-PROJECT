package com.example.potla_vms.client.dto;

import java.util.List;
import java.util.Map;

/** Public rules the registration form needs (which documents are required, upload limits). */
public record RegistrationConfigResponse(List<String> requiredDocuments, Map<String, String> conditionalDocuments,
                                         List<String> documentTypes, int maxFileSizeMb,
                                         List<String> allowedExtensions, boolean allowResubmission) {
}
