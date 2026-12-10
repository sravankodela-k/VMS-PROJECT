package com.example.potla_vms.common.notification;

import java.util.Collection;

import org.springframework.data.domain.Pageable;

import com.example.potla_vms.common.response.PageResponse;

public interface NotificationService {

    void notifyUser(Long userId, String type, String title, String message, String link);

    void notifyUsers(Collection<Long> userIds, String type, String title, String message, String link);

    /** Notifies every active Super Admin plus every active user whose role holds the permission. */
    void notifyStaffWithPermission(String permissionCode, String type, String title, String message, String link);

    PageResponse<NotificationResponse> mine(boolean unreadOnly, Pageable pageable);

    long unreadCount();

    void markRead(Long notificationId);

    int markAllRead();
}
