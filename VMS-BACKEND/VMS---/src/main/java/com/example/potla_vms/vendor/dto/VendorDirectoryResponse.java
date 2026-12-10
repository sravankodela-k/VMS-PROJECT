package com.example.potla_vms.vendor.dto;

/** What clients may see about an approved vendor ("Client: view approved"): no KYC, bank or contact data. */
public record VendorDirectoryResponse(Long id, String agencyName, String tier, String city, String state,
                                      String country, String website, String description) {
}
