package com.example.potla_vms.allocation.service;

import java.util.Collection;
import java.util.Map;

/**
 * Source of the 0-100 performance score used by vendor matching.
 * The default implementation derives it from allocation history (response rate and SLA record). When candidate
 * submission, interview and placement data exists, provide another bean marked {@code @Primary} to use it instead.
 */
public interface VendorPerformanceProvider {

    /** Score per vendor id; every requested id is present in the result. */
    Map<Long, Integer> scores(Collection<Long> vendorIds);
}
