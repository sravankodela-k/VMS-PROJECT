package com.example.potla_vms.auth.service;

import java.util.List;

import com.example.potla_vms.auth.dto.SessionResponse;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserSession;
import com.example.potla_vms.common.util.ClientInfo;

public interface SessionService {

    /** Creates a session; if the user already has too many active devices the least recently used is signed out. */
    UserSession createSession(User user, ClientInfo client);

    /** Validates the session (revoked / expired / idle) and refreshes its last-activity time. */
    SessionCheckResult checkAndTouch(String sessionId, Long userId);

    List<SessionResponse> listActiveSessions(Long userId, String currentSessionId);

    /** Signs a single device out. The session must belong to ownerUserId. */
    void revokeSession(Long ownerUserId, String sessionId, String reason, ClientInfo client);

    /** Signs out every device of the user except exceptSessionId (may be null) and records a security event. */
    int revokeOtherSessions(Long userId, String exceptSessionId, String reason, ClientInfo client);

    /** Internal: revoke without recording an event (callers record their own event). */
    void revokeAllForUser(Long userId, String reason, String exceptSessionId);

    /** Internal: revoke by session id (used by logout). */
    void revokeBySessionId(String sessionId, String reason);
}
