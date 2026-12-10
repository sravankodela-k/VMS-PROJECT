package com.example.potla_vms.common.notification;

import java.time.Instant;

public record NotificationResponse(Long id, String type, String title, String message, String link, boolean read,
                                   Instant createdAt) {
}
