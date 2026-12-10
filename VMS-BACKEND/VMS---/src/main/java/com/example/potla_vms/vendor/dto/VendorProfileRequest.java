package com.example.potla_vms.vendor.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Agency details, KYC identifiers and contact details (registration and later profile edits). */
public record VendorProfileRequest(
        @NotBlank(message = "Agency name is required") @Size(max = 200, message = "Agency name is too long") String agencyName,
        @Pattern(regexp = VendorRules.REGISTRATION_REGEX, message = VendorRules.REGISTRATION_MESSAGE) String registrationNumber,
        @Pattern(regexp = VendorRules.PAN_REGEX, message = VendorRules.PAN_MESSAGE) String panNumber,
        @Pattern(regexp = VendorRules.GST_REGEX, message = VendorRules.GST_MESSAGE) String gstNumber,
        @Size(max = 255, message = "Website is too long")
        @Pattern(regexp = VendorRules.WEBSITE_REGEX, message = VendorRules.WEBSITE_MESSAGE) String website,
        @Size(max = 1000, message = "Description is too long") String description,
        @NotBlank(message = "Address is required") @Size(max = 200, message = "Address is too long") String addressLine1,
        @Size(max = 200, message = "Address is too long") String addressLine2,
        @NotBlank(message = "City is required") @Size(max = 100, message = "City is too long") String city,
        @Size(max = 100, message = "State is too long") String state,
        @Pattern(regexp = VendorRules.POSTAL_REGEX, message = VendorRules.POSTAL_MESSAGE) String postalCode,
        @NotBlank(message = "Country is required") @Size(max = 100, message = "Country is too long") String country,
        @NotBlank(message = "Contact name is required") @Size(max = 150, message = "Contact name is too long") String contactName,
        @NotBlank(message = "Contact email is required") @Email(message = "Enter a valid email address")
        @Size(max = 190, message = "Email is too long") String contactEmail,
        @NotBlank(message = "Contact phone is required")
        @Pattern(regexp = VendorRules.PHONE_REGEX, message = VendorRules.PHONE_MESSAGE) String contactPhone) {
}
