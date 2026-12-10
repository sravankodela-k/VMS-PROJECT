package com.example.potla_vms.vendor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.example.potla_vms.common.security.AesGcmEncryptionService;
import com.example.potla_vms.common.security.EncryptionProperties;
import com.example.potla_vms.support.TestFixtures;
import com.example.potla_vms.support.VendorFixtures;
import com.example.potla_vms.vendor.dto.BankDetailsRequest;
import com.example.potla_vms.vendor.dto.VendorAdminRequest;
import com.example.potla_vms.vendor.dto.VendorRegistrationRequest;
import com.example.potla_vms.vendor.entity.BankAccountType;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

class EncryptionAndRulesTest {

    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private Set<String> invalid(Object target) {
        return validator.validate(target).stream().map(v -> v.getPropertyPath().toString())
                .collect(java.util.stream.Collectors.toSet());
    }

    // ------------------------------------------------------------ encryption

    private static byte[] key(int fill) {
        byte[] k = new byte[32];
        java.util.Arrays.fill(k, (byte) fill);
        return k;
    }

    @Test
    void encryptsAndDecryptsAndNeverStoresPlainText() {
        AesGcmEncryptionService service = new AesGcmEncryptionService(key(7));
        String cipher = service.encrypt("123456789012");
        assertFalse(cipher.contains("123456789012"));
        assertTrue(cipher.startsWith("v1:"));
        assertEquals("123456789012", service.decrypt(cipher));
    }

    @Test
    void everyEncryptionUsesAFreshIv() {
        AesGcmEncryptionService service = new AesGcmEncryptionService(key(7));
        assertNotEquals(service.encrypt("123456789012"), service.encrypt("123456789012"));
    }

    @Test
    void tamperedOrForeignCiphertextIsRejected() {
        AesGcmEncryptionService service = new AesGcmEncryptionService(key(7));
        String cipher = service.encrypt("123456789012");
        String tampered = cipher.substring(0, cipher.length() - 4) + (cipher.endsWith("AAAA") ? "BBBB" : "AAAA");
        assertThrows(IllegalStateException.class, () -> service.decrypt(tampered));
        assertThrows(IllegalStateException.class, () -> new AesGcmEncryptionService(key(9)).decrypt(cipher));
        assertThrows(IllegalStateException.class, () -> service.decrypt("plain-text"));
    }

    @Test
    void keyMustBe32Bytes() {
        assertThrows(IllegalStateException.class, () -> new AesGcmEncryptionService(new byte[16]));
        assertThrows(IllegalStateException.class, () -> new AesGcmEncryptionService((byte[]) null));
    }

    @Test
    void usesTheConfiguredKeyWhenGiven(@TempDir Path root) {
        String base64 = Base64.getEncoder().encodeToString(key(3));
        var app = TestFixtures.propsWithStorage(root.toString());
        AesGcmEncryptionService a = new AesGcmEncryptionService(new EncryptionProperties(base64), app);
        AesGcmEncryptionService b = new AesGcmEncryptionService(new EncryptionProperties(base64), app);
        assertEquals("9876543210", b.decrypt(a.encrypt("9876543210")));
        assertFalse(Files.exists(root.resolve(".data-key")), "no key file when a key is configured");
    }

    @Test
    void generatesAndReusesAKeyFileWhenNoKeyIsConfigured(@TempDir Path root) {
        var app = TestFixtures.propsWithStorage(root.toString());
        AesGcmEncryptionService first = new AesGcmEncryptionService(new EncryptionProperties(""), app);
        String cipher = first.encrypt("123456789012");
        assertTrue(Files.isRegularFile(root.resolve(".data-key")));
        // a restart (new instance) finds the same key, so stored data stays readable
        AesGcmEncryptionService second = new AesGcmEncryptionService(new EncryptionProperties(""), app);
        assertEquals("123456789012", second.decrypt(cipher));
    }

    // ------------------------------------------------------------ validation

    @Test
    void validAgencyDetailsPass() {
        assertTrue(invalid(VendorFixtures.profile("Talent Bridge", "ABCDE1234F", "29ABCDE1234F1Z5", "U12345KA2020PTC123456")).isEmpty());
        assertTrue(invalid(VendorFixtures.profile("Talent Bridge", "abcde1234f", null, null)).isEmpty());
    }

    @Test
    void invalidAgencyDetailsAreRejected() {
        var bad = new com.example.potla_vms.vendor.dto.VendorProfileRequest("", "x", "BAD", "123", "ftp://x", null, "", null,
                "", null, "!!", "", "", "not-mail", "12");
        Set<String> fields = invalid(bad);
        assertTrue(fields.containsAll(Set.of("agencyName", "registrationNumber", "panNumber", "gstNumber", "website",
                "addressLine1", "city", "postalCode", "country", "contactName", "contactEmail", "contactPhone")), fields.toString());
    }

    @Test
    void bankDetailsRulesAreEnforced() {
        Set<String> bad = invalid(new BankDetailsRequest("", "", null, "123", "BADIFSC", null));
        assertTrue(bad.containsAll(Set.of("accountHolderName", "bankName", "accountNumber", "ifscCode", "accountType")), bad.toString());
        assertTrue(invalid(new BankDetailsRequest("Talent Bridge", "HDFC Bank", "MG Road", "123456789012", "hdfc0001234", BankAccountType.CURRENT)).isEmpty());
        // a blank account number is allowed in the request (it keeps the stored number on update)
        assertTrue(invalid(new BankDetailsRequest("Talent Bridge", "HDFC Bank", null, "", "HDFC0001234", BankAccountType.SAVINGS)).isEmpty());
    }

    @Test
    void registrationValidatesNestedAgencyAccountAndBank() {
        var request = new VendorRegistrationRequest(VendorFixtures.profile("", "bad", null, null),
                new VendorAdminRequest("", "no-mail", "abc", "weak"),
                new BankDetailsRequest("", "", null, "1", "x", null));
        Set<String> bad = invalid(request);
        assertTrue(bad.contains("agency.agencyName"), bad.toString());
        assertTrue(bad.containsAll(Set.of("admin.fullName", "admin.email", "admin.phone", "admin.password")), bad.toString());
        assertTrue(bad.contains("bank.ifscCode"), bad.toString());
    }
}
