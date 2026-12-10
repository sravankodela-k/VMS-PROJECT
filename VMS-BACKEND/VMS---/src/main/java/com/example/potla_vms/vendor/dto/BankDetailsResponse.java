package com.example.potla_vms.vendor.dto;

import java.time.Instant;

/** Account numbers are always masked here (only the last four digits). */
public record BankDetailsResponse(boolean configured, String accountHolderName, String bankName, String branchName,
                                  String accountNumberMasked, String ifscCode, String accountType, Instant updatedAt) {
}
