package com.example.potla_vms.vendor.mapper;

import java.time.LocalDate;
import java.util.List;

import com.example.potla_vms.vendor.dto.AgreementResponse;
import com.example.potla_vms.vendor.dto.BankDetailsResponse;
import com.example.potla_vms.vendor.dto.VendorDirectoryResponse;
import com.example.potla_vms.vendor.dto.VendorDocumentResponse;
import com.example.potla_vms.vendor.dto.VendorResponse;
import com.example.potla_vms.vendor.dto.VendorSummaryResponse;
import com.example.potla_vms.vendor.dto.VendorUserResponse;
import com.example.potla_vms.vendor.entity.AgreementStatus;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorAgreement;
import com.example.potla_vms.vendor.entity.VendorBankDetails;
import com.example.potla_vms.vendor.entity.VendorDocument;
import com.example.potla_vms.vendor.entity.VendorUser;

public final class VendorMapper {

    private VendorMapper() {
    }

    public static VendorResponse toResponse(Vendor v, List<String> required, List<String> missing,
                                            boolean canResubmit, boolean vendorAdmin) {
        return new VendorResponse(v.getId(), v.getAgencyName(), v.getRegistrationNumber(), v.getPanNumber(),
                v.getGstNumber(), v.getWebsite(), v.getDescription(), v.getAddressLine1(), v.getAddressLine2(),
                v.getCity(), v.getState(), v.getPostalCode(), v.getCountry(), v.getContactName(), v.getContactEmail(),
                v.getContactPhone(), v.getStatus().name(), v.getStatusReason(), v.getStatusChangedAt(),
                v.getTier() != null ? v.getTier().name() : null, v.getTierChangedAt(), v.getSubmittedAt(),
                v.getReviewedAt(), v.getResubmissionCount(), required, missing, canResubmit, vendorAdmin,
                v.getCreatedAt());
    }

    public static VendorSummaryResponse toSummary(Vendor v) {
        return new VendorSummaryResponse(v.getId(), v.getAgencyName(), v.getCity(), v.getCountry(),
                v.getStatus().name(), v.getTier() != null ? v.getTier().name() : null, v.getContactName(),
                v.getContactEmail(), v.getSubmittedAt(), v.getReviewedAt());
    }

    public static VendorDirectoryResponse toDirectory(Vendor v) {
        return new VendorDirectoryResponse(v.getId(), v.getAgencyName(), v.getTier() != null ? v.getTier().name() : null,
                v.getCity(), v.getState(), v.getCountry(), v.getWebsite(), v.getDescription());
    }

    public static VendorDocumentResponse toDocument(VendorDocument d) {
        return new VendorDocumentResponse(d.getId(), d.getDocumentType().name(), d.getFileName(), d.getContentType(),
                d.getSizeBytes(), d.getReviewStatus().name(), d.getReviewRemark(), d.getReviewedAt(), d.getUploadedAt());
    }

    /** The account number is never part of this response: only the last four digits. */
    public static BankDetailsResponse toBank(VendorBankDetails b) {
        return new BankDetailsResponse(true, b.getAccountHolderName(), b.getBankName(), b.getBranchName(),
                "XXXXXXXX" + b.getAccountLast4(), b.getIfscCode(), b.getAccountType().name(), b.getUpdatedAt());
    }

    public static AgreementResponse toAgreement(VendorAgreement a) {
        String status = a.getStatus().name();
        if (a.getStatus() == AgreementStatus.ACTIVE && a.getExpiryDate() != null && a.getExpiryDate().isBefore(LocalDate.now())) {
            status = "EXPIRED";
        }
        return new AgreementResponse(a.getId(), a.getAgreementNumber(), a.getTitle(), a.getEffectiveDate(),
                a.getExpiryDate(), a.getReplacementGuaranteeDays(), a.getNotes(), status, a.getTerminationReason(),
                a.getTerminatedAt());
    }

    public static VendorUserResponse toUser(VendorUser vu) {
        var u = vu.getUser();
        return new VendorUserResponse(u.getId(), u.getEmail(), u.getFullName(), u.getPhone(), u.getStatus().name(),
                u.isLocked(), u.isMustChangePassword(), vu.isVendorAdmin(), u.getLastLoginAt(), vu.getCreatedAt());
    }

    public static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public static String cleanUpper(String value) {
        String v = clean(value);
        return v == null ? null : v.toUpperCase();
    }
}
