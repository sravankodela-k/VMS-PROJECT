package com.example.potla_vms.client.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BillingConfigRequest(
        @NotBlank(message = "Billing name is required") @Size(max = 200, message = "Billing name is too long") String billingName,
        @NotBlank(message = "Address is required") @Size(max = 200, message = "Address is too long") String addressLine1,
        @Size(max = 200, message = "Address is too long") String addressLine2,
        @NotBlank(message = "City is required") @Size(max = 100, message = "City is too long") String city,
        @Size(max = 100, message = "State is too long") String state,
        @Pattern(regexp = ClientRules.POSTAL_REGEX, message = ClientRules.POSTAL_MESSAGE) String postalCode,
        @NotBlank(message = "Country is required") @Size(max = 100, message = "Country is too long") String country,
        @NotBlank(message = "Billing email is required") @Email(message = "Enter a valid email address")
        @Size(max = 190, message = "Email is too long") String billingEmail,
        @Pattern(regexp = ClientRules.OPTIONAL_PHONE_REGEX, message = ClientRules.PHONE_MESSAGE) String billingPhone,
        @Pattern(regexp = ClientRules.GST_REGEX, message = ClientRules.GST_MESSAGE) String gstNumber,
        @Min(value = 0, message = "Payment terms cannot be negative") @Max(value = 180, message = "Payment terms cannot exceed 180 days") int paymentTermsDays,
        @NotBlank(message = "Currency is required")
        @Pattern(regexp = ClientRules.CURRENCY_REGEX, message = "Currency must be one of INR, USD, EUR, GBP, AED, SGD, AUD") String currency,
        @Size(max = 500, message = "Instructions are too long") String invoiceInstructions) {
}
