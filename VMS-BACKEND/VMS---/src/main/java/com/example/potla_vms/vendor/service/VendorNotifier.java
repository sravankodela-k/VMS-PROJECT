package com.example.potla_vms.vendor.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.common.exception.ApiException;
import com.example.potla_vms.common.mail.EmailService;
import com.example.potla_vms.common.notification.NotificationService;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.repository.VendorUserRepository;

/** In-app and email notifications around the vendor lifecycle. Email failures never break the business action. */
@Component
public class VendorNotifier {

    private static final Logger log = LoggerFactory.getLogger(VendorNotifier.class);

    private final VendorUserRepository vendorUserRepository;
    private final NotificationService notifications;
    private final EmailService emailService;

    public VendorNotifier(VendorUserRepository vendorUserRepository, NotificationService notifications,
                          EmailService emailService) {
        this.vendorUserRepository = vendorUserRepository;
        this.notifications = notifications;
        this.emailService = emailService;
    }

    /** In-app notification for the agency administrators. */
    public void inApp(Long vendorId, String type, String title, String message, String link) {
        List<Long> ids = vendorUserRepository
                .findByVendor_IdAndVendorAdminTrueAndUser_Status(vendorId, UserStatus.ACTIVE).stream()
                .map(vu -> vu.getUser().getId()).toList();
        if (!ids.isEmpty()) {
            notifications.notifyUsers(ids, type, title, message, link);
        }
    }

    /** In-app notification for VMS staff who review vendors (Super Admin and holders of VENDOR_REVIEW). */
    public void staff(String type, String title, String message, String link) {
        notifications.notifyStaffWithPermission("VENDOR_REVIEW", type, title, message, link);
    }

    public void emailContact(Vendor vendor, String subject, String message) {
        email(vendor.getContactEmail(), vendor.getContactName(), subject, message);
    }

    public void email(String to, String name, String subject, String message) {
        String body = "Hello " + name + ",\n\n" + message + "\n\nVMS - Vendor Management System\n";
        try {
            emailService.sendMessage(to, subject, body);
        } catch (ApiException e) {
            log.warn("Notification email could not be delivered: {}", e.getErrorCode());
        }
    }
}
