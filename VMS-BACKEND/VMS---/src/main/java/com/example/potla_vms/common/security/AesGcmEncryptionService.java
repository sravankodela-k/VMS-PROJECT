package com.example.potla_vms.common.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.potla_vms.common.config.AppProperties;

/** AES-256-GCM: authenticated encryption with a fresh random IV for every value. */
@Service
public class AesGcmEncryptionService implements DataEncryptionService {

    private static final Logger log = LoggerFactory.getLogger(AesGcmEncryptionService.class);
    private static final String PREFIX = "v1:";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    @Autowired
    public AesGcmEncryptionService(EncryptionProperties properties, AppProperties app) {
        this(resolveKey(properties.key(), Paths.get(app.storage().root()).toAbsolutePath().normalize()));
    }

    public AesGcmEncryptionService(byte[] keyBytes) {
        if (keyBytes == null || keyBytes.length != 32) {
            throw new IllegalStateException("The data encryption key must be exactly 32 bytes (Base64 encoded).");
        }
        this.key = new SecretKeySpec(keyBytes, "AES");
    }

    @Override
    public String encrypt(String plainText) {
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[IV_BYTES + encrypted.length];
            System.arraycopy(iv, 0, combined, 0, IV_BYTES);
            System.arraycopy(encrypted, 0, combined, IV_BYTES, encrypted.length);
            return PREFIX + Base64.getEncoder().encodeToString(combined);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Encryption failed", e);
        }
    }

    @Override
    public String decrypt(String cipherText) {
        try {
            if (cipherText == null || !cipherText.startsWith(PREFIX)) {
                throw new IllegalStateException("Unsupported encrypted value");
            }
            byte[] combined = Base64.getDecoder().decode(cipherText.substring(PREFIX.length()));
            byte[] iv = Arrays.copyOfRange(combined, 0, IV_BYTES);
            byte[] encrypted = Arrays.copyOfRange(combined, IV_BYTES, combined.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("The value could not be decrypted (wrong key or corrupted data)", e);
        }
    }

    private static byte[] resolveKey(String configured, Path storageRoot) {
        if (configured != null && !configured.isBlank()) {
            return Base64.getDecoder().decode(configured.trim());
        }
        Path keyFile = storageRoot.resolve(".data-key");
        try {
            if (Files.isRegularFile(keyFile)) {
                return Base64.getDecoder().decode(Files.readString(keyFile, StandardCharsets.US_ASCII).trim());
            }
            byte[] generated = new byte[32];
            new SecureRandom().nextBytes(generated);
            Files.createDirectories(storageRoot);
            Files.writeString(keyFile, Base64.getEncoder().encodeToString(generated), StandardCharsets.US_ASCII);
            try {
                Files.setPosixFilePermissions(keyFile, PosixFilePermissions.fromString("rw-------"));
            } catch (UnsupportedOperationException | IOException ignored) {
                // not a POSIX file system (e.g. Windows): the folder's own permissions apply
            }
            log.warn("VMS_DATA_KEY is not set: a data encryption key was generated in {}. Back it up with the database, "
                    + "and set VMS_DATA_KEY from a secret store in production.", keyFile);
            return generated;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read or create the data encryption key file " + keyFile, e);
        }
    }
}
