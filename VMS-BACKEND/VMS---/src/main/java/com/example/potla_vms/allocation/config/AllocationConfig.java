package com.example.potla_vms.allocation.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Module 5 wiring: settings plus scheduling for the allocation expiry / SLA job. */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(AllocationSettings.class)
public class AllocationConfig {
}
