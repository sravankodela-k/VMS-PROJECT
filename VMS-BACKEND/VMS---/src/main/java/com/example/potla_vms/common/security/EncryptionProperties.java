package com.example.potla_vms.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Key for encrypting sensitive data at rest (vendor bank account numbers): Base64 of 32 random bytes.
 * If empty, a key file is created inside the storage folder on first use (fine for development; set
 * VMS_DATA_KEY from a secret store in production).
 */
@ConfigurationProperties(prefix = "app.data-encryption")
public record EncryptionProperties(@DefaultValue("") String key) {
}
