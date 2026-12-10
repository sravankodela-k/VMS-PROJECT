package com.example.potla_vms.vendor.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Module 3 settings ("app.vendor.*"). */
@ConfigurationProperties(prefix = "app.vendor")
public record VendorSettings(@DefaultValue("AGREEMENT") List<String> requiredDocuments,
                             @DefaultValue("true") boolean allowResubmission) {
}
