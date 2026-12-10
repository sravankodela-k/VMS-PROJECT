package com.example.potla_vms.common.storage;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.web.multipart.MultipartFile;

import com.example.potla_vms.common.exception.BusinessRuleException;

/**
 * Upload validation: size, allowed type and a check that the file's first bytes really match its extension
 * (so a renamed executable is refused). This is not an antivirus scan; plug one in before production if needed.
 */
public final class FileValidator {

    public static final List<String> ALLOWED_EXTENSIONS = List.of("pdf", "jpg", "jpeg", "png");

    private static final Map<String, String> CONTENT_TYPES = Map.of(
            "pdf", "application/pdf", "jpg", "image/jpeg", "jpeg", "image/jpeg", "png", "image/png");

    public record ValidatedFile(String extension, String contentType, String safeFileName) {
    }

    private FileValidator() {
    }

    public static ValidatedFile validate(MultipartFile file, long maxBytes) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("FILE_EMPTY", "The selected file is empty.");
        }
        if (file.getSize() > maxBytes) {
            throw new BusinessRuleException("FILE_TOO_LARGE",
                    "The file is larger than the allowed " + (maxBytes / (1024 * 1024)) + " MB.");
        }
        String safeName = sanitizeFileName(file.getOriginalFilename());
        int dot = safeName.lastIndexOf('.');
        String extension = dot < 0 ? "" : safeName.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessRuleException("FILE_TYPE_NOT_ALLOWED", "Only PDF, JPG and PNG files are allowed.");
        }
        byte[] head;
        try (InputStream in = file.getInputStream()) {
            head = in.readNBytes(8);
        } catch (IOException e) {
            throw new BusinessRuleException("FILE_UNREADABLE", "The file could not be read.");
        }
        if (!matchesSignature(extension, head)) {
            throw new BusinessRuleException("FILE_CONTENT_MISMATCH",
                    "The file content does not match its type. Upload a genuine PDF, JPG or PNG file.");
        }
        return new ValidatedFile(extension, CONTENT_TYPES.get(extension), safeName);
    }

    static boolean matchesSignature(String extension, byte[] head) {
        return switch (extension) {
            case "pdf" -> startsWith(head, 0x25, 0x50, 0x44, 0x46); // %PDF
            case "jpg", "jpeg" -> startsWith(head, 0xFF, 0xD8, 0xFF);
            case "png" -> startsWith(head, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A);
            default -> false;
        };
    }

    private static boolean startsWith(byte[] head, int... signature) {
        if (head.length < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if ((head[i] & 0xFF) != signature[i]) {
                return false;
            }
        }
        return true;
    }

    /** Removes any path, control characters and odd symbols from a client-supplied file name. */
    static String sanitizeFileName(String original) {
        String name = original == null ? "" : original;
        name = name.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        name = name.replaceAll("[\\p{Cntrl}\"<>|:*?]", "").trim();
        if (name.length() > 150) {
            String ext = name.contains(".") ? name.substring(name.lastIndexOf('.')) : "";
            name = name.substring(0, 150 - ext.length()) + ext;
        }
        return name.isEmpty() ? "document" : name;
    }
}
