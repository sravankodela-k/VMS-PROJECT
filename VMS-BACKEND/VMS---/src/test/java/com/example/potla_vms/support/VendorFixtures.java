package com.example.potla_vms.support;

import java.time.Instant;
import java.util.List;

import org.springframework.test.util.ReflectionTestUtils;

import com.example.potla_vms.vendor.config.VendorSettings;
import com.example.potla_vms.vendor.dto.VendorProfileRequest;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorStatus;

public final class VendorFixtures {

    private VendorFixtures() {
    }

    public static VendorSettings settings() {
        return new VendorSettings(List.of("AGREEMENT"), true);
    }

    public static Vendor vendor(long id, VendorStatus status) {
        Vendor v = new Vendor();
        ReflectionTestUtils.setField(v, "id", id);
        v.setAgencyName("Talent Bridge Staffing");
        v.setPanNumber("ABCDE1234F");
        v.setGstNumber("29ABCDE1234F1Z5");
        v.setAddressLine1("12 Brigade Road");
        v.setCity("Bengaluru");
        v.setCountry("India");
        v.setContactName("Vik Vendor");
        v.setContactEmail("vik@talentbridge.test");
        v.setContactPhone("9876543210");
        v.setStatus(status);
        v.setStatusChangedAt(Instant.now());
        v.setSubmittedAt(Instant.now());
        return v;
    }

    public static VendorProfileRequest profile(String name, String pan, String gst, String registration) {
        return new VendorProfileRequest(name, registration, pan, gst, "https://talentbridge.example", "Staffing partner",
                "12 Brigade Road", null, "Bengaluru", "Karnataka", "560001", "India", "Vik Vendor",
                "vik@talentbridge.test", "9876543210");
    }
}
