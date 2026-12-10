package com.example.potla_vms.vendor.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.example.potla_vms.vendor.config.VendorSettings;
import com.example.potla_vms.vendor.entity.DocumentReviewStatus;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorDocumentType;
import com.example.potla_vms.vendor.repository.VendorBankDetailsRepository;
import com.example.potla_vms.vendor.repository.VendorDocumentRepository;

/**
 * Which documents a vendor must provide ("applicable PAN / GST / bank / agreement documents validated"):
 * the configured base list (default: the signed AGREEMENT), the PAN card when a PAN is given, the GST certificate when
 * a GSTIN is given, and a bank proof when bank details are on file.
 */
@Component
public class RequiredVendorDocumentPolicy {

    private final List<VendorDocumentType> base;
    private final VendorDocumentRepository documents;
    private final VendorBankDetailsRepository bankDetails;

    public RequiredVendorDocumentPolicy(VendorSettings settings, VendorDocumentRepository documents,
                                        VendorBankDetailsRepository bankDetails) {
        this.documents = documents;
        this.bankDetails = bankDetails;
        this.base = settings.requiredDocuments().stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(s -> VendorDocumentType.valueOf(s.toUpperCase()))
                .toList();
    }

    public List<VendorDocumentType> baseRequired() {
        return base;
    }

    public List<VendorDocumentType> requiredFor(String panNumber, String gstNumber, boolean hasBankDetails) {
        List<VendorDocumentType> required = new ArrayList<>(base);
        addIf(required, panNumber != null && !panNumber.isBlank(), VendorDocumentType.PAN_CARD);
        addIf(required, gstNumber != null && !gstNumber.isBlank(), VendorDocumentType.GST_CERTIFICATE);
        addIf(required, hasBankDetails, VendorDocumentType.BANK_PROOF);
        return required;
    }

    public List<VendorDocumentType> requiredFor(Vendor vendor) {
        return requiredFor(vendor.getPanNumber(), vendor.getGstNumber(), bankDetails.existsByVendor_Id(vendor.getId()));
    }

    /** Required types without any document yet (a rejected document does not count). */
    public List<VendorDocumentType> missingFor(Vendor vendor) {
        return requiredFor(vendor).stream()
                .filter(t -> !documents.existsByVendor_IdAndDocumentTypeAndReviewStatusNot(vendor.getId(), t,
                        DocumentReviewStatus.REJECTED))
                .toList();
    }

    public List<VendorDocumentType> missingFrom(String panNumber, String gstNumber, boolean hasBankDetails,
                                                Set<VendorDocumentType> provided) {
        return requiredFor(panNumber, gstNumber, hasBankDetails).stream().filter(t -> !provided.contains(t)).toList();
    }

    public static String names(List<VendorDocumentType> types) {
        return types.stream().map(t -> t.name().replace('_', ' ').toLowerCase()).collect(Collectors.joining(", "));
    }

    private static void addIf(List<VendorDocumentType> list, boolean condition, VendorDocumentType type) {
        if (condition && !list.contains(type)) {
            list.add(type);
        }
    }
}
