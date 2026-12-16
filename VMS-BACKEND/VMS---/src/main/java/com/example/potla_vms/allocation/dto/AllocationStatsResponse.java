package com.example.potla_vms.allocation.dto;

public record AllocationStatsResponse(long total, long pending, long accepted, long declined, long expired,
                                      long revoked, long overdue) {
}
