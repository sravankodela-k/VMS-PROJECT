package com.example.potla_vms.client.mapper;

import java.util.List;

import com.example.potla_vms.client.dto.BillingConfigResponse;
import com.example.potla_vms.client.dto.ClientDocumentResponse;
import com.example.potla_vms.client.dto.ClientResponse;
import com.example.potla_vms.client.dto.ClientSummaryResponse;
import com.example.potla_vms.client.dto.ContactResponse;
import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.entity.ClientBillingConfig;
import com.example.potla_vms.client.entity.ClientContact;
import com.example.potla_vms.client.entity.ClientDocument;

public final class ClientMapper {

    private ClientMapper() {
    }

    public static ClientResponse toResponse(Client c, List<String> required, List<String> missing, boolean canResubmit) {
        return new ClientResponse(c.getId(), c.getCompanyName(), c.getRegistrationNumber(), c.getPanNumber(),
                c.getGstNumber(), c.getIndustry(), c.getWebsite(), c.getDescription(), c.getAddressLine1(),
                c.getAddressLine2(), c.getCity(), c.getState(), c.getPostalCode(), c.getCountry(),
                c.getStatus().name(), c.getStatusReason(), c.getStatusChangedAt(), c.getSubmittedAt(),
                c.getReviewedAt(), c.getResubmissionCount(), required, missing, canResubmit, c.getCreatedAt());
    }

    public static ClientSummaryResponse toSummary(Client c, ClientContact primary) {
        return new ClientSummaryResponse(c.getId(), c.getCompanyName(), c.getIndustry(), c.getCity(), c.getCountry(),
                c.getStatus().name(), primary != null ? primary.getName() : null,
                primary != null ? primary.getEmail() : null, primary != null ? primary.getPhone() : null,
                c.getSubmittedAt(), c.getReviewedAt());
    }

    public static ClientDocumentResponse toDocument(ClientDocument d) {
        return new ClientDocumentResponse(d.getId(), d.getDocumentType().name(), d.getFileName(), d.getContentType(),
                d.getSizeBytes(), d.getReviewStatus().name(), d.getReviewRemark(), d.getReviewedAt(), d.getUploadedAt());
    }

    public static ContactResponse toContact(ClientContact c) {
        return new ContactResponse(c.getId(), c.getContactType().name(), c.getName(), c.getDesignation(), c.getEmail(),
                c.getPhone(), c.isPrimaryContact());
    }

    public static BillingConfigResponse toBilling(ClientBillingConfig b) {
        return new BillingConfigResponse(true, b.getBillingName(), b.getAddressLine1(), b.getAddressLine2(),
                b.getCity(), b.getState(), b.getPostalCode(), b.getCountry(), b.getBillingEmail(), b.getBillingPhone(),
                b.getGstNumber(), b.getPaymentTermsDays(), b.getCurrency(), b.getInvoiceInstructions());
    }

    /** Blank values become null so optional columns stay clean. */
    public static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public static String cleanUpper(String value) {
        String v = clean(value);
        return v == null ? null : v.toUpperCase();
    }
}
