package com.example.potla_vms.client.dto;

public record BillingConfigResponse(boolean configured, String billingName, String addressLine1, String addressLine2,
                                    String city, String state, String postalCode, String country,
                                    String billingEmail, String billingPhone, String gstNumber,
                                    int paymentTermsDays, String currency, String invoiceInstructions) {
}
