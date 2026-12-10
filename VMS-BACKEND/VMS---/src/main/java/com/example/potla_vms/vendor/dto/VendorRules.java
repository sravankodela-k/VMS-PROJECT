package com.example.potla_vms.vendor.dto;

/** Validation patterns for vendor identifiers, contacts and bank data (Indian PAN / GSTIN / IFSC). */
public final class VendorRules {

    public static final String PAN_REGEX = "(?i)^$|^[A-Z]{5}[0-9]{4}[A-Z]$";
    public static final String PAN_MESSAGE = "PAN must look like ABCDE1234F";
    public static final String GST_REGEX = "(?i)^$|^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$";
    public static final String GST_MESSAGE = "GSTIN must be 15 characters, e.g. 29ABCDE1234F1Z5";
    public static final String REGISTRATION_REGEX = "^$|^[A-Za-z0-9/\\-]{5,30}$";
    public static final String REGISTRATION_MESSAGE = "Registration number must be 5-30 letters, digits, '/' or '-'";
    public static final String PHONE_REGEX = "^\\+?[0-9\\-\\s]{7,20}$";
    public static final String OPTIONAL_PHONE_REGEX = "^$|^\\+?[0-9\\-\\s]{7,20}$";
    public static final String PHONE_MESSAGE = "Enter a valid phone number";
    public static final String WEBSITE_REGEX = "^$|^https?://[^\\s]{3,240}$";
    public static final String WEBSITE_MESSAGE = "Website must start with http:// or https://";
    public static final String POSTAL_REGEX = "^$|^[A-Za-z0-9 \\-]{3,12}$";
    public static final String POSTAL_MESSAGE = "Enter a valid postal code";
    public static final String IFSC_REGEX = "(?i)^[A-Z]{4}0[A-Z0-9]{6}$";
    public static final String IFSC_MESSAGE = "IFSC must look like HDFC0001234";
    public static final String ACCOUNT_REGEX = "^$|^[0-9]{9,18}$";
    public static final String ACCOUNT_MESSAGE = "Account number must be 9-18 digits";

    private VendorRules() {
    }
}
