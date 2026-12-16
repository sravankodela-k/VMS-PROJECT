package com.example.potla_vms.allocation.service.impl;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.allocation.config.AllocationSettings;
import com.example.potla_vms.allocation.entity.AllocationStatus;
import com.example.potla_vms.allocation.repository.AllocationRepository;
import com.example.potla_vms.allocation.service.VendorPerformanceProvider;

/**
 * Performance from allocation history: 60% response rate (accepted / answered or expired) and 40% SLA record
 * (accepted allocations that did not breach). Vendors with too little history get a neutral score.
 */
@Component
public class AllocationHistoryPerformanceProvider implements VendorPerformanceProvider {

    private final AllocationRepository allocationRepository;
    private final AllocationSettings settings;

    public AllocationHistoryPerformanceProvider(AllocationRepository allocationRepository, AllocationSettings settings) {
        this.allocationRepository = allocationRepository;
        this.settings = settings;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Integer> scores(Collection<Long> vendorIds) {
        Map<Long, Integer> result = new HashMap<>();
        if (vendorIds == null || vendorIds.isEmpty()) {
            return result;
        }
        Map<Long, long[]> counts = new HashMap<>(); // [accepted, declined, expired]
        for (Object[] row : allocationRepository.countByVendorAndStatus(vendorIds)) {
            long[] c = counts.computeIfAbsent((Long) row[0], k -> new long[3]);
            long n = ((Number) row[2]).longValue();
            AllocationStatus status = (AllocationStatus) row[1];
            if (status == AllocationStatus.ACCEPTED) {
                c[0] += n;
            } else if (status == AllocationStatus.DECLINED) {
                c[1] += n;
            } else if (status == AllocationStatus.EXPIRED) {
                c[2] += n;
            }
        }
        Map<Long, Long> breaches = new HashMap<>();
        for (Object[] row : allocationRepository.countSlaBreachesByVendor(vendorIds)) {
            breaches.put((Long) row[0], ((Number) row[1]).longValue());
        }
        for (Long id : vendorIds) {
            long[] c = counts.getOrDefault(id, new long[3]);
            result.put(id, score(c[0], c[1], c[2], breaches.getOrDefault(id, 0L)));
        }
        return result;
    }

    int score(long accepted, long declined, long expired, long breached) {
        long answered = accepted + declined + expired;
        if (answered < settings.minPerformanceSample()) {
            return clamp(settings.neutralPerformanceScore());
        }
        double responseRate = (double) accepted / answered;
        double slaRate = accepted == 0 ? 1.0 : 1.0 - Math.min(1.0, (double) breached / accepted);
        return clamp((int) Math.round(100 * (0.6 * responseRate + 0.4 * slaRate)));
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(100, v));
    }
}
