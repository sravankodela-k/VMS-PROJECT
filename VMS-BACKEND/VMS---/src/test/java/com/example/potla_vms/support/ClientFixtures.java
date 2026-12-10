package com.example.potla_vms.support;

import java.time.Instant;

import org.springframework.test.util.ReflectionTestUtils;

import com.example.potla_vms.client.dto.ClientProfileRequest;
import com.example.potla_vms.client.entity.Client;
import com.example.potla_vms.client.entity.ClientStatus;

public final class ClientFixtures {

    private ClientFixtures() {
    }

    public static Client client(long id, ClientStatus status) {
        Client c = new Client();
        ReflectionTestUtils.setField(c, "id", id);
        c.setCompanyName("Acme Corp");
        c.setPanNumber("ABCDE1234F");
        c.setGstNumber("29ABCDE1234F1Z5");
        c.setAddressLine1("1 Main Road");
        c.setCity("Bengaluru");
        c.setCountry("India");
        c.setStatus(status);
        c.setStatusChangedAt(Instant.now());
        c.setSubmittedAt(Instant.now());
        return c;
    }

    public static ClientProfileRequest profile(String name, String pan, String gst, String registration) {
        return new ClientProfileRequest(name, registration, pan, gst, "IT", "https://acme.example", "1 Main Road", null,
                "Bengaluru", "Karnataka", "560001", "India", "About us");
    }

    public static byte[] pdfBytes() {
        return "%PDF-1.4\n%test document\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
    }
}
