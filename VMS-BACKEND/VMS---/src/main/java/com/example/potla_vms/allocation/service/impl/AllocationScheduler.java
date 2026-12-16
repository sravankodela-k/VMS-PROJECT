package com.example.potla_vms.allocation.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.example.potla_vms.allocation.config.AllocationSettings;
import com.example.potla_vms.allocation.service.AllocationService;

/**
 * Background job: expires allocations the vendor did not answer in time (applying the reallocation policy) and flags
 * SLA breaches. Each allocation is handled in its own transaction, so one failure never blocks the others.
 * Disable with {@code app.allocation.scheduler-enabled=false}.
 */
@Component
@ConditionalOnProperty(name = "app.allocation.scheduler-enabled", havingValue = "true", matchIfMissing = true)
public class AllocationScheduler {

    private static final Logger log = LoggerFactory.getLogger(AllocationScheduler.class);

    private final AllocationService allocationService;
    private final AllocationSettings settings;

    public AllocationScheduler(AllocationService allocationService, AllocationSettings settings) {
        this.allocationService = allocationService;
        this.settings = settings;
    }

    @Scheduled(fixedDelayString = "${app.allocation.scan-interval-ms:60000}",
            initialDelayString = "${app.allocation.scan-interval-ms:60000}")
    public void run() {
        runOnce();
    }

    /** One pass; public so it can be triggered from tests. */
    public void runOnce() {
        int limit = settings.scanBatchSize();
        try {
            for (Long id : allocationService.findExpirableIds(limit)) {
                try {
                    allocationService.expire(id);
                } catch (RuntimeException e) {
                    log.warn("Could not expire allocation {}: {}", id, e.getMessage());
                }
            }
            for (Long id : allocationService.findSlaBreachIds(limit)) {
                try {
                    allocationService.flagSlaBreach(id);
                } catch (RuntimeException e) {
                    log.warn("Could not flag SLA breach on allocation {}: {}", id, e.getMessage());
                }
            }
        } catch (RuntimeException e) {
            log.warn("Allocation maintenance run failed: {}", e.getMessage());
        }
    }
}
