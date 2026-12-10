package com.example.potla_vms.common.audit;

import java.util.List;

public interface AuditLogService {

    /** Records an action performed by the currently signed-in user (or by "system" when nobody is signed in). */
    void record(String entityType, Long entityId, String action, String oldValue, String newValue, String reason);

    /** Records an action for an explicit actor (e.g. a self-registering user who is not signed in yet). */
    void recordAs(Long userId, String email, String entityType, Long entityId, String action, String oldValue,
                  String newValue, String reason);

    /** Newest first. */
    List<AuditLogResponse> history(String entityType, Long entityId);
}
