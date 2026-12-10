package com.example.potla_vms.requirement.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.common.exception.ApiException;
import com.example.potla_vms.common.mail.EmailService;
import com.example.potla_vms.common.notification.NotificationService;
import com.example.potla_vms.requirement.entity.ApproverType;
import com.example.potla_vms.requirement.entity.Requirement;
import com.example.potla_vms.requirement.entity.RequirementApproval;

/** In-app and email notifications for requirement submission, multi-level approval, rejection, and lifecycle changes. */
@Component
public class RequirementNotifier {

    private static final Logger log = LoggerFactory.getLogger(RequirementNotifier.class);

    private final UserRepository userRepository;
    private final NotificationService notifications;
    private final EmailService emailService;

    public RequirementNotifier(UserRepository userRepository, NotificationService notifications,
                               EmailService emailService) {
        this.userRepository = userRepository;
        this.notifications = notifications;
        this.emailService = emailService;
    }

    public void notifyPendingApprover(Requirement req, RequirementApproval step) {
        String link = "/requirements/" + req.getId();
        String title = "Requirement awaiting approval (" + step.getLevelName() + ")";
        String msg = req.getRequirementCode() + " · " + req.getTitle() + " (" + req.getClient().getCompanyName()
                + ") is awaiting level " + step.getLevelOrder() + " approval.";

        if (step.getApproverType() == ApproverType.SUPER_ADMIN) {
            notifications.notifyStaffWithPermission("REQUIREMENT_APPROVE", "REQUIREMENT_APPROVAL_PENDING",
                    title, msg, link);
        } else if (step.getApproverType() == ApproverType.CLIENT_ADMIN) {
            List<Long> ids = userRepository
                    .findByClientIdAndClientAdminTrueAndStatus(req.getClient().getId(), UserStatus.ACTIVE)
                    .stream().map(User::getId).toList();
            if (!ids.isEmpty()) {
                notifications.notifyUsers(ids, "REQUIREMENT_APPROVAL_PENDING", title, msg, link);
            }
        } else if (step.getApproverType() == ApproverType.CLIENT_USER && step.getAssignedApproverId() != null) {
            notifications.notifyUser(step.getAssignedApproverId(), "REQUIREMENT_APPROVAL_PENDING", title, msg, link);
            userRepository.findById(step.getAssignedApproverId())
                    .ifPresent(u -> sendEmail(u.getEmail(), u.getFullName(), title, msg));
        }
    }

    public void notifyApproved(Requirement req) {
        String link = "/requirements/" + req.getId();
        String title = "Requirement approved and open";
        String msg = req.getRequirementCode() + " · " + req.getTitle()
                + " has completed approval and is now Open for allocation.";
        notifyClientOwnerAndAdmins(req, "REQUIREMENT_APPROVED", title, msg, link);
    }

    public void notifyRejected(Requirement req, String comments) {
        String link = "/requirements/" + req.getId();
        String title = "Requirement rejected";
        String msg = req.getRequirementCode() + " · " + req.getTitle() + " was rejected. Reason: " + comments;
        notifyClientOwnerAndAdmins(req, "REQUIREMENT_REJECTED", title, msg, link);
    }

    public void notifyStatusChange(Requirement req, String type, String title, String message) {
        notifyClientOwnerAndAdmins(req, type, title, message, "/requirements/" + req.getId());
    }

    private void notifyClientOwnerAndAdmins(Requirement req, String type, String title, String message, String link) {
        List<Long> ids = new java.util.ArrayList<>(
                userRepository.findByClientIdAndClientAdminTrueAndStatus(req.getClient().getId(), UserStatus.ACTIVE)
                        .stream().map(User::getId).toList());
        if (req.getSubmittedBy() != null && !ids.contains(req.getSubmittedBy())) {
            ids.add(req.getSubmittedBy());
        }
        if (!ids.isEmpty()) {
            notifications.notifyUsers(ids, type, title, message, link);
        }
        if (req.getSubmittedBy() != null) {
            userRepository.findById(req.getSubmittedBy())
                    .ifPresent(u -> sendEmail(u.getEmail(), u.getFullName(), "VMS - " + title, message));
        }
    }

    private void sendEmail(String to, String name, String subject, String message) {
        String body = "Hello " + name + ",\n\n" + message + "\n\nVMS - Vendor Management System\n";
        try {
            emailService.sendMessage(to, subject, body);
        } catch (ApiException e) {
            log.warn("Requirement notification email could not be delivered: {}", e.getErrorCode());
        }
    }
}
