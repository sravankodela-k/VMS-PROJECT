package com.example.potla_vms.common.notification;

import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserStatus;
import com.example.potla_vms.auth.repository.RoleRepository;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.response.PageResponse;
import com.example.potla_vms.common.security.SecurityUtils;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository repository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public NotificationServiceImpl(NotificationRepository repository, UserRepository userRepository,
                                   RoleRepository roleRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    @Override
    @Transactional
    public void notifyUser(Long userId, String type, String title, String message, String link) {
        notifyUsers(List.of(userId), type, title, message, link);
    }

    @Override
    @Transactional
    public void notifyUsers(Collection<Long> userIds, String type, String title, String message, String link) {
        Instant now = Instant.now();
        for (Long userId : new HashSet<>(userIds)) {
            Notification n = new Notification();
            n.setUser(userRepository.getReferenceById(userId));
            n.setType(type);
            n.setTitle(truncate(title, 150));
            n.setMessage(truncate(message, 500));
            n.setLink(link);
            n.setCreatedAt(now);
            repository.save(n);
        }
    }

    @Override
    @Transactional
    public void notifyStaffWithPermission(String permissionCode, String type, String title, String message,
                                          String link) {
        Set<Long> roleIds = new HashSet<>(roleRepository.findIdsByPermissionCode(permissionCode));
        roleRepository.findByName(RoleNames.SUPER_ADMIN).ifPresent(r -> roleIds.add(r.getId()));
        if (roleIds.isEmpty()) {
            return;
        }
        List<Long> userIds = userRepository.findByRole_IdInAndStatus(roleIds, UserStatus.ACTIVE).stream()
                .map(User::getId).toList();
        notifyUsers(userIds, type, title, message, link);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> mine(boolean unreadOnly, Pageable pageable) {
        Long userId = SecurityUtils.requireCurrentUser().userId();
        var page = unreadOnly
                ? repository.findByUser_IdAndReadAtIsNull(userId, pageable)
                : repository.findByUser_Id(userId, pageable);
        return PageResponse.of(page.map(n -> new NotificationResponse(n.getId(), n.getType(), n.getTitle(),
                n.getMessage(), n.getLink(), n.getReadAt() != null, n.getCreatedAt())));
    }

    @Override
    @Transactional(readOnly = true)
    public long unreadCount() {
        return repository.countByUser_IdAndReadAtIsNull(SecurityUtils.requireCurrentUser().userId());
    }

    @Override
    @Transactional
    public void markRead(Long notificationId) {
        Notification n = repository.findByIdAndUser_Id(notificationId, SecurityUtils.requireCurrentUser().userId())
                .orElseThrow(() -> new ResourceNotFoundException("NOTIFICATION_NOT_FOUND", "Notification not found."));
        if (n.getReadAt() == null) {
            n.setReadAt(Instant.now());
            repository.save(n);
        }
    }

    @Override
    @Transactional
    public int markAllRead() {
        return repository.markAllRead(SecurityUtils.requireCurrentUser().userId(), Instant.now());
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
