package com.example.potla_vms.common.audit;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.common.security.SecurityUtils;

@Service
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository repository;

    public AuditLogServiceImpl(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void record(String entityType, Long entityId, String action, String oldValue, String newValue,
                       String reason) {
        Long userId = SecurityUtils.currentUser().map(u -> u.userId()).orElse(null);
        String email = SecurityUtils.currentUser().map(u -> u.email()).orElse("system");
        recordAs(userId, email, entityType, entityId, action, oldValue, newValue, reason);
    }

    @Override
    @Transactional
    public void recordAs(Long userId, String email, String entityType, Long entityId, String action, String oldValue,
                         String newValue, String reason) {
        AuditLog log = new AuditLog();
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setAction(action);
        log.setOldValue(truncate(oldValue, 100));
        log.setNewValue(truncate(newValue, 100));
        log.setReason(truncate(reason, 500));
        log.setPerformedBy(userId);
        log.setPerformedByEmail(truncate(email, 190));
        log.setCreatedAt(Instant.now());
        repository.save(log);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLogResponse> history(String entityType, Long entityId) {
        return repository.findByEntityTypeAndEntityIdOrderByCreatedAtDescIdDesc(entityType, entityId).stream()
                .map(l -> new AuditLogResponse(l.getId(), l.getAction(), l.getOldValue(), l.getNewValue(),
                        l.getReason(), l.getPerformedByEmail(), l.getCreatedAt()))
                .toList();
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
