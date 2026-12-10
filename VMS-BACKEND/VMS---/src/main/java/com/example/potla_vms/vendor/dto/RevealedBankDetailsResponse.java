package com.example.potla_vms.vendor.dto;

public record RevealedBankDetailsResponse(String accountHolderName, String bankName, String branchName,
                                          String accountNumber, String ifscCode, String accountType) {
}
