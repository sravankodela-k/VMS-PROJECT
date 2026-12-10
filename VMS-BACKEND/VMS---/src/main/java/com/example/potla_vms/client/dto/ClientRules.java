package com.example.potla_vms.client.dto;

/** Validation patterns for company identifiers and contact data (Indian tax / company identifiers). */
public final class ClientRules {

    public static final String PAN_REGEX = "(?i)^$|^[A-Z]{5}[0-9]{4}[A-Z]$";
    public static final String PAN_MESSAGE = "PAN must look like ABCDE1234F";
    public static final String GST_REGEX = "(?i)^$|^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$";
    public static final String GST_MESSAGE = "GSTIN must be 15 characters, e.g. 29ABCDE1234F1Z5";
    public static final String REGISTRATION_REGEX = "^$|^[A-Za-z0-9/\\-]{5,30}$";
    public static final String REGISTRATION_MESSAGE = "Company registration number must be 5-30 letters, digits, '/' or '-'";
    public static final String PHONE_REGEX = "^\\+?[0-9\\-\\s]{7,20}$";
    public static final String PHONE_MESSAGE = "Enter a valid phone number";
    public static final String OPTIONAL_PHONE_REGEX = "^$|^\\+?[0-9\\-\\s]{7,20}$";
    public static final String WEBSITE_REGEX = "^$|^https?://[^\\s]{3,240}$";
    public static final String WEBSITE_MESSAGE = "Website must start with http:// or https://";
    public static final String POSTAL_REGEX = "^$|^[A-Za-z0-9 \\-]{3,12}$";
    public static final String POSTAL_MESSAGE = "Enter a valid postal code";
    public static final String CURRENCY_REGEX = "^(INR|USD|EUR|GBP|AED|SGD|AUD)$";

    private ClientRules() {
    }
}
