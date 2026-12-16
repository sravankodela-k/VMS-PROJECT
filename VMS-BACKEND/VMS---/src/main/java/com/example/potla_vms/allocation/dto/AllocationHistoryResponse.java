package com.example.potla_vms.allocation.dto;

import java.time.Instant;

public record AllocationHistoryResponse(Long id, String action, String oldStatus, String newStatus, String comments,
                                        String performedByName, String performedByEmail, Instant createdAt) {
}
