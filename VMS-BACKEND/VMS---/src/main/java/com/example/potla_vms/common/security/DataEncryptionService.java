package com.example.potla_vms.common.security;

/** Reversible encryption for sensitive values stored in the database (e.g. bank account numbers). */
public interface DataEncryptionService {

    String encrypt(String plainText);

    /** @throws IllegalStateException if the value is corrupted or was encrypted with another key */
    String decrypt(String cipherText);
}
