package com.example.potla_vms.common.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import com.example.potla_vms.common.exception.BusinessRuleException;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.support.ClientFixtures;
import com.example.potla_vms.support.TestFixtures;

class FileStorageTests {

    private static final long MAX = 5L * 1024 * 1024;

    private MockMultipartFile file(String name, byte[] content) {
        return new MockMultipartFile("file", name, "application/octet-stream", content);
    }

    @Test
    void acceptsGenuinePdfJpgAndPng() {
        assertEquals("pdf", FileValidator.validate(file("kyc.PDF", ClientFixtures.pdfBytes()), MAX).extension());
        byte[] jpg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0};
        assertEquals("image/jpeg", FileValidator.validate(file("a.jpeg", jpg), MAX).contentType());
        byte[] png = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        assertEquals("image/png", FileValidator.validate(file("a.png", png), MAX).contentType());
    }

    @Test
    void rejectsDisallowedTypesEmptyAndOversizedFiles() {
        assertEquals("FILE_TYPE_NOT_ALLOWED", assertThrows(BusinessRuleException.class,
                () -> FileValidator.validate(file("run.exe", "MZ....".getBytes(StandardCharsets.US_ASCII)), MAX)).getErrorCode());
        assertEquals("FILE_TYPE_NOT_ALLOWED", assertThrows(BusinessRuleException.class,
                () -> FileValidator.validate(file("noextension", ClientFixtures.pdfBytes()), MAX)).getErrorCode());
        assertEquals("FILE_EMPTY", assertThrows(BusinessRuleException.class,
                () -> FileValidator.validate(file("a.pdf", new byte[0]), MAX)).getErrorCode());
        assertEquals("FILE_TOO_LARGE", assertThrows(BusinessRuleException.class,
                () -> FileValidator.validate(file("a.pdf", ClientFixtures.pdfBytes()), 5)).getErrorCode());
    }

    @Test
    void rejectsARenamedFileWhoseContentDoesNotMatchItsExtension() {
        assertEquals("FILE_CONTENT_MISMATCH", assertThrows(BusinessRuleException.class,
                () -> FileValidator.validate(file("virus.pdf", "MZ\u0090\u0000 this is an exe".getBytes(StandardCharsets.ISO_8859_1)), MAX)).getErrorCode());
        assertEquals("FILE_CONTENT_MISMATCH", assertThrows(BusinessRuleException.class,
                () -> FileValidator.validate(file("pic.png", ClientFixtures.pdfBytes()), MAX)).getErrorCode());
    }

    @Test
    void sanitizesClientSuppliedFileNames() {
        assertEquals("passwd.pdf", FileValidator.sanitizeFileName("../../etc/passwd.pdf"));
        assertEquals("evil.pdf", FileValidator.sanitizeFileName("C:\\Users\\me\\evil.pdf"));
        assertEquals("document", FileValidator.sanitizeFileName("   "));
        assertFalse(FileValidator.sanitizeFileName("a<b>|c\".pdf").matches(".*[<>|\"].*"));
        assertTrue(FileValidator.sanitizeFileName("x".repeat(400) + ".pdf").length() <= 150);
    }

    @Test
    void storesLoadsAndDeletesFilesUnderTheStorageRoot(@TempDir Path root) throws Exception {
        LocalFileStorageService storage = new LocalFileStorageService(TestFixtures.propsWithStorage(root.toString()));
        String key = storage.store(file("a.pdf", ClientFixtures.pdfBytes()), "clients/7", "pdf");

        assertTrue(key.startsWith("clients/7/") && key.endsWith(".pdf"));
        assertTrue(Files.isRegularFile(root.resolve(key)));
        Resource resource = storage.load(key);
        try (InputStream in = resource.getInputStream()) {
            assertEquals("%PDF", new String(in.readNBytes(4), StandardCharsets.US_ASCII));
        }
        storage.delete(key);
        assertFalse(Files.exists(root.resolve(key)));
        assertThrows(ResourceNotFoundException.class, () -> storage.load(key));
    }

    @Test
    void refusesKeysThatEscapeTheStorageRoot(@TempDir Path root) {
        LocalFileStorageService storage = new LocalFileStorageService(TestFixtures.propsWithStorage(root.toString()));
        assertThrows(IllegalArgumentException.class, () -> storage.load("../../etc/passwd"));
        assertThrows(IllegalArgumentException.class, () -> storage.load("clients/../../secret.txt"));
    }
}
