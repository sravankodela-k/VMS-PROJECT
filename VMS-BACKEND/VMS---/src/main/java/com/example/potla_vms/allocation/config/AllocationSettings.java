package com.example.potla_vms.allocation.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Module 5 settings ("app.allocation.*"). Every value has a default, so nothing has to be added to
 * application.properties.
 *
 * @param schedulerEnabled        run the background job that expires unanswered allocations and flags SLA breaches
 * @param scanIntervalMs          delay between two runs of that job
 * @param scanBatchSize           maximum allocations processed per run and per check
 * @param dueSoonDays             a submission deadline this many days away (or fewer) shows as DUE_SOON
 * @param neutralPerformanceScore performance score used for vendors without enough history
 * @param minPerformanceSample    answered allocations needed before a vendor's own history is trusted
 */
@ConfigurationProperties(prefix = "app.allocation")
public record AllocationSettings(@DefaultValue("true") boolean schedulerEnabled,
                                 @DefaultValue("60000") long scanIntervalMs,
                                 @DefaultValue("100") int scanBatchSize,
                                 @DefaultValue("2") int dueSoonDays,
                                 @DefaultValue("70") int neutralPerformanceScore,
                                 @DefaultValue("3") int minPerformanceSample) {
}
