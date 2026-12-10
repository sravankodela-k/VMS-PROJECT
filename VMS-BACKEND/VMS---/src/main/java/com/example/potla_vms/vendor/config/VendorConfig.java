package com.example.potla_vms.vendor.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import com.example.potla_vms.common.security.EncryptionProperties;

@Configuration
@EnableConfigurationProperties({VendorSettings.class, EncryptionProperties.class})
public class VendorConfig {
}
