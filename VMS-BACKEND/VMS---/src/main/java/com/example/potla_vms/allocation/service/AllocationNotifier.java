package com.example.potla_vms.allocation.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.example.potla_vms.allocation.entity.Allocation;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.common.exception.ApiException;
import com.example.potla_vms.common.mail.EmailService;
import com.example.potla_vms.common.notification.NotificationService;
import com.example.potla_vms.vendor.entity.Vendor;
import com.example.potla_vms.vendor.entity.VendorUser;
import com.example.potla_vms.vendor.repository.VendorUserRepository;

/** In-app and email notifications for the allocation lifecycle. Email failures never break the business action. */
@Component
public class AllocationNotifier {

    private static final Logger log = LoggerFactory.getLogger(AllocationNotifier.class);

    private final VendorUserRepository vendorUserRepository;
    private final NotificationService notifications;
    private final EmailService emailService;

    public AllocationNotifier(VendorUserRepository vendorUserRepository, NotificationService notifications,
                              EmailService emailService) {
        this.vendorUserRepository = vendorUserRepository;
        this.notifications = notifications;
        this.emailService = emailService;
    }

    public void offered(Allocation a) {
        String title = "New requirement allocated to your agency";
        String msg = label(a) + " has been allocated to you. Please accept or decline before "
                + a.getResponseDeadline() + ". Submission deadline: " + a.getSubmissionDeadline()
                + ", up to " + a.getSubmissionCap() + " candidates.";
        toVendor(a, "ALLOCATION_RECEIVED", title, msg);
        email(a.getVendor(), title, msg);
    }

    public void accepted(Allocation a) {
        toStaff(a, "ALLOCATION_ACCEPTED", "Allocation accepted",
                a.getVendor().getAgencyName() + " accepted " + label(a) + ".");
    }

    public void declined(Allocation a) {
        toStaff(a, "ALLOCATION_DECLINED", "Allocation declined",
                a.getVendor().getAgencyName() + " declined " + label(a) + ". Reason: " + a.getDeclineReason());
    }

    public void expired(Allocation a) {
        String msg = "The response window for " + label(a) + " elapsed without an answer; the allocation has expired.";
        toVendor(a, "ALLOCATION_EXPIRED", "Allocation expired", msg);
        toStaff(a, "ALLOCATION_EXPIRED", "Allocation expired", a.getVendor().getAgencyName() + ": " + msg);
    }

    public void revoked(Allocation a, String reason) {
        String title = "Allocation revoked";
        String msg = label(a) + " was withdrawn from your agency. Reason: " + reason;
        toVendor(a, "ALLOCATION_REVOKED", title, msg);
        email(a.getVendor(), title, msg);
    }

    public void termsChanged(Allocation a, String summary) {
        String msg = "The terms of " + label(a) + " changed: " + summary;
        toVendor(a, "ALLOCATION_UPDATED", "Allocation terms updated", msg);
    }

    public void slaBreached(Allocation a) {
        String msg = "No candidate was submitted for " + label(a) + " within the " + a.getSlaHours() + "h SLA.";
        toVendor(a, "ALLOCATION_SLA_BREACH", "Allocation SLA missed", msg);
        toStaff(a, "ALLOCATION_SLA_BREACH", "Allocation SLA missed", a.getVendor().getAgencyName() + ": " + msg);
    }

    public void autoReallocationSkipped(Allocation source, String why) {
        toStaff(source, "ALLOCATION_REALLOCATION_NEEDED", "Allocation needs reassignment",
                label(source) + " (" + source.getVendor().getAgencyName() + " / " + source.getStatus().name()
                        + ") was not reassigned automatically: " + why);
    }

    private void toVendor(Allocation a, String type, String title, String msg) {
        List<Long> ids = vendorUserRepository.findByVendor_IdOrderByUser_FullNameAsc(a.getVendor().getId()).stream()
                .map(VendorUser::getUser)
                .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                .map(u -> u.getId()).toList();
        if (!ids.isEmpty()) {
            notifications.notifyUsers(ids, type, title, msg, "/allocations/" + a.getId());
        }
    }

    private void toStaff(Allocation a, String type, String title, String msg) {
        notifications.notifyStaffWithPermission("ALLOCATION_VIEW", type, title, msg, "/allocations/" + a.getId());
    }

    private static String label(Allocation a) {
        return a.getRequirement().getRequirementCode() + " \u00b7 " + a.getRequirement().getTitle();
    }

    private void email(Vendor vendor, String subject, String message) {
        String body = "Hello " + vendor.getContactName() + ",\n\n" + message + "\n\nVMS - Vendor Management System\n";
        try {
            emailService.sendMessage(vendor.getContactEmail(), subject, body);
        } catch (ApiException e) {
            log.warn("Allocation notification email could not be delivered: {}", e.getErrorCode());
        }
    }
}
