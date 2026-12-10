package com.example.potla_vms.client.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Company details and KYC identifiers (used for registration and for later profile edits). */
public record ClientProfileRequest(
        @NotBlank(message = "Company name is required") @Size(max = 200, message = "Company name is too long") String companyName,
        @Pattern(regexp = ClientRules.REGISTRATION_REGEX, message = ClientRules.REGISTRATION_MESSAGE) String registrationNumber,
        @Pattern(regexp = ClientRules.PAN_REGEX, message = ClientRules.PAN_MESSAGE) String panNumber,
        @Pattern(regexp = ClientRules.GST_REGEX, message = ClientRules.GST_MESSAGE) String gstNumber,
        @Size(max = 100, message = "Industry is too long") String industry,
        @Size(max = 255, message = "Website is too long")
        @Pattern(regexp = ClientRules.WEBSITE_REGEX, message = ClientRules.WEBSITE_MESSAGE) String website,
        @NotBlank(message = "Address is required") @Size(max = 200, message = "Address is too long") String addressLine1,
        @Size(max = 200, message = "Address is too long") String addressLine2,
        @NotBlank(message = "City is required") @Size(max = 100, message = "City is too long") String city,
        @Size(max = 100, message = "State is too long") String state,
        @Pattern(regexp = ClientRules.POSTAL_REGEX, message = ClientRules.POSTAL_MESSAGE) String postalCode,
        @NotBlank(message = "Country is required") @Size(max = 100, message = "Country is too long") String country,
        @Size(max = 1000, message = "Description is too long") String description) {
}
