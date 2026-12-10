package com.example.potla_vms.client.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.entity.DocumentType;
import com.example.potla_vms.client.entity.ReviewStatus;
import com.example.potla_vms.client.repository.ClientDocumentRepository;
import com.example.potla_vms.common.config.AppProperties;

/**
 * Which KYC documents a client must provide ("applicable ... required documents validated"):
 * the configured base list, plus the PAN card when a PAN is given and the GST certificate when a GSTIN is given.
 */
@Component
public class RequiredDocumentPolicy {

    private final List<DocumentType> base;
    private final ClientDocumentRepository documents;

    public RequiredDocumentPolicy(AppProperties props, ClientDocumentRepository documents) {
        this.documents = documents;
        this.base = props.client().requiredDocuments().stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(s -> DocumentType.valueOf(s.toUpperCase()))
                .toList();
    }

    public List<DocumentType> baseRequired() {
        return base;
    }

    public List<DocumentType> requiredFor(String panNumber, String gstNumber) {
        List<DocumentType> required = new ArrayList<>(base);
        if (panNumber != null && !panNumber.isBlank() && !required.contains(DocumentType.PAN_CARD)) {
            required.add(DocumentType.PAN_CARD);
        }
        if (gstNumber != null && !gstNumber.isBlank() && !required.contains(DocumentType.GST_CERTIFICATE)) {
            required.add(DocumentType.GST_CERTIFICATE);
        }
        return required;
    }

    public List<DocumentType> requiredFor(Client client) {
        return requiredFor(client.getPanNumber(), client.getGstNumber());
    }

    /** Required types that have no document yet (a rejected document does not count). */
    public List<DocumentType> missingFor(Client client) {
        return requiredFor(client).stream()
                .filter(type -> !documents.existsByClient_IdAndDocumentTypeAndReviewStatusNot(
                        client.getId(), type, ReviewStatus.REJECTED))
                .toList();
    }

    /** Required types that are not in the given set of provided types (used before the client exists). */
    public List<DocumentType> missingFrom(String panNumber, String gstNumber, Set<DocumentType> provided) {
        return requiredFor(panNumber, gstNumber).stream().filter(t -> !provided.contains(t)).toList();
    }

    public static String names(List<DocumentType> types) {
        return types.stream().map(t -> t.name().replace('_', ' ').toLowerCase()).collect(Collectors.joining(", "));
    }
}
