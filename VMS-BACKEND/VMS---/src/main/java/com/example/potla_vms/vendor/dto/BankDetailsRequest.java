package com.example.potla_vms.vendor.dto;

import com.example.potla_vms.vendor.entity.BankAccountType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** accountNumber may be left blank on an update to keep the stored number. */
public record BankDetailsRequest(
        @NotBlank(message = "Account holder name is required") @Size(max = 200, message = "Name is too long") String accountHolderName,
        @NotBlank(message = "Bank name is required") @Size(max = 150, message = "Bank name is too long") String bankName,
        @Size(max = 150, message = "Branch is too long") String branchName,
        @Pattern(regexp = VendorRules.ACCOUNT_REGEX, message = VendorRules.ACCOUNT_MESSAGE) String accountNumber,
        @NotBlank(message = "IFSC code is required")
        @Pattern(regexp = VendorRules.IFSC_REGEX, message = VendorRules.IFSC_MESSAGE) String ifscCode,
        @NotNull(message = "Account type is required") BankAccountType accountType) {
}
