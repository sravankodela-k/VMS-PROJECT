package com.example.potla_vms.client.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.client.repository.ClientContactRepository;
import com.example.potla_vms.common.exception.ApiException;
import com.example.potla_vms.common.mail.EmailService;
import com.example.potla_vms.common.notification.NotificationService;

/** In-app and email notifications around the client lifecycle. Email failures never break the business action. */
@Component
public class ClientNotifier {

    private static final Logger log = LoggerFactory.getLogger(ClientNotifier.class);

    private final UserRepository userRepository;
    private final ClientContactRepository contactRepository;
    private final NotificationService notifications;
    private final EmailService emailService;

    public ClientNotifier(UserRepository userRepository, ClientContactRepository contactRepository,
                          NotificationService notifications, EmailService emailService) {
        this.userRepository = userRepository;
        this.contactRepository = contactRepository;
        this.notifications = notifications;
        this.emailService = emailService;
    }

    /** In-app notification for the company administrators of the client. */
    public void inApp(Long clientId, String type, String title, String message, String link) {
        List<Long> ids = userRepository.findByClientIdAndClientAdminTrueAndStatus(clientId, UserStatus.ACTIVE).stream()
                .map(User::getId).toList();
        if (!ids.isEmpty()) {
            notifications.notifyUsers(ids, type, title, message, link);
        }
    }

    /** In-app notification for VMS staff who review clients (Super Admin and holders of CLIENT_REVIEW). */
    public void staff(String type, String title, String message, String link) {
        notifications.notifyStaffWithPermission("CLIENT_REVIEW", type, title, message, link);
    }

    /** Email to the client's primary contact. */
    public void emailPrimaryContact(Long clientId, String subject, String message) {
        contactRepository.findFirstByClient_IdAndPrimaryContactTrue(clientId)
                .ifPresent(c -> email(c.getEmail(), c.getName(), subject, message));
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
