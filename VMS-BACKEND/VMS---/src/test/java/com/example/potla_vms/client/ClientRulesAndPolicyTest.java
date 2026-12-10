package com.example.potla_vms.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.example.potla_vms.client.dto.BillingConfigRequest;
import com.example.potla_vms.client.dto.ClientAdminRequest;
import com.example.potla_vms.client.dto.ClientProfileRequest;
import com.example.potla_vms.client.dto.ClientRegistrationRequest;
import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.entity.ClientStatus;
import com.example.potla_vms.client.entity.DocumentType;
import com.example.potla_vms.client.entity.ReviewStatus;
import com.example.potla_vms.client.repository.ClientDocumentRepository;
import com.example.potla_vms.client.service.RequiredDocumentPolicy;
import com.example.potla_vms.support.ClientFixtures;
import com.example.potla_vms.support.TestFixtures;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

class ClientRulesAndPolicyTest {

    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private Set<String> invalidFields(Object target) {
        return validator.validate(target).stream().map(v -> v.getPropertyPath().toString())
                .collect(java.util.stream.Collectors.toSet());
    }

    // ------------------------------------------------------------ field validation

    @Test
    void validCompanyDetailsPassValidation() {
        assertTrue(invalidFields(ClientFixtures.profile("Acme", "ABCDE1234F", "29ABCDE1234F1Z5", "U12345KA2020PTC123456")).isEmpty());
        // identifiers are optional individually and may be written in lower case
        assertTrue(invalidFields(ClientFixtures.profile("Acme", "abcde1234f", null, null)).isEmpty());
    }

    @Test
    void invalidIdentifiersAndContactDataAreRejected() {
        Set<String> bad = invalidFields(new ClientProfileRequest("", "x", "BAD-PAN", "123", null, "ftp://x", "", null,
                "", null, "!!", "", null));
        assertTrue(bad.containsAll(Set.of("companyName", "registrationNumber", "panNumber", "gstNumber", "website",
                "addressLine1", "city", "postalCode", "country")), bad.toString());
    }

    @Test
    void registrationRequestValidatesNestedCompanyAndAdminDetails() {
        ClientRegistrationRequest request = new ClientRegistrationRequest(
                ClientFixtures.profile("", "bad", null, null),
                new ClientAdminRequest("", "not-an-email", "abc", null, "weak"));
        Set<String> bad = invalidFields(request);
        assertTrue(bad.contains("company.companyName"), bad.toString());
        assertTrue(bad.contains("company.panNumber"), bad.toString());
        assertTrue(bad.containsAll(Set.of("admin.fullName", "admin.email", "admin.phone", "admin.password")), bad.toString());
    }

    @Test
    void billingConfigRulesAreEnforced() {
        BillingConfigRequest bad = new BillingConfigRequest("", "", null, "", null, "", "", "x", "12", "bad", 400, "XYZ", null);
        Set<String> fields = invalidFields(bad);
        assertTrue(fields.containsAll(Set.of("billingName", "addressLine1", "city", "country", "billingEmail",
                "billingPhone", "gstNumber", "paymentTermsDays", "currency")), fields.toString());
        BillingConfigRequest good = new BillingConfigRequest("Acme Pvt Ltd", "1 Road", null, "Pune", null, "411001", "India",
                "accounts@acme.test", null, null, 45, "INR", null);
        assertTrue(invalidFields(good).isEmpty());
    }

    // ------------------------------------------------------------ required documents

    @Test
    void panAndGstDocumentsAreRequiredOnlyWhenThoseIdentifiersAreGiven() {
        RequiredDocumentPolicy policy = new RequiredDocumentPolicy(TestFixtures.props(), mock(ClientDocumentRepository.class));
        assertEquals(List.of(DocumentType.INCORPORATION_CERTIFICATE), policy.requiredFor(null, null));
        assertEquals(List.of(DocumentType.INCORPORATION_CERTIFICATE, DocumentType.PAN_CARD), policy.requiredFor("ABCDE1234F", ""));
        assertEquals(List.of(DocumentType.INCORPORATION_CERTIFICATE, DocumentType.PAN_CARD, DocumentType.GST_CERTIFICATE),
                policy.requiredFor("ABCDE1234F", "29ABCDE1234F1Z5"));
    }

    @Test
    void missingDocumentsIgnoreRejectedOnes() {
        ClientDocumentRepository docs = mock(ClientDocumentRepository.class);
        Client client = ClientFixtures.client(3, ClientStatus.PENDING);
        when(docs.existsByClient_IdAndDocumentTypeAndReviewStatusNot(anyLong(), any(), eq(ReviewStatus.REJECTED))).thenReturn(false);
        when(docs.existsByClient_IdAndDocumentTypeAndReviewStatusNot(3L, DocumentType.INCORPORATION_CERTIFICATE, ReviewStatus.REJECTED))
                .thenReturn(true);
        RequiredDocumentPolicy policy = new RequiredDocumentPolicy(TestFixtures.props(), docs);
        assertEquals(List.of(DocumentType.PAN_CARD, DocumentType.GST_CERTIFICATE), policy.missingFor(client));
        assertEquals(List.of(DocumentType.GST_CERTIFICATE),
                policy.missingFrom("ABCDE1234F", "29ABCDE1234F1Z5", Set.of(DocumentType.INCORPORATION_CERTIFICATE, DocumentType.PAN_CARD)));
    }
}
