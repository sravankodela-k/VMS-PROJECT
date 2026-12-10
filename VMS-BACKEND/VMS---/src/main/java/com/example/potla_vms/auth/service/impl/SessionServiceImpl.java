package com.example.potla_vms.auth.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.potla_vms.auth.dto.SessionResponse;
import com.example.potla_vms.auth.entity.SecurityEventType;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserSession;
import com.example.potla_vms.auth.mapper.AuthMapper;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.auth.repository.UserSessionRepository;
import com.example.potla_vms.auth.service.LoginHistoryService;
import com.example.potla_vms.auth.service.SessionCheckResult;
import com.example.potla_vms.auth.service.SessionService;
import com.example.potla_vms.common.config.AppProperties;
import com.example.potla_vms.common.exception.ResourceNotFoundException;
import com.example.potla_vms.common.util.ClientInfo;
import com.example.potla_vms.common.util.DeviceInfo;

@Service
public class SessionServiceImpl implements SessionService {

    private static final long TOUCH_INTERVAL_SECONDS = 30;

    private final UserSessionRepository repository;
    private final UserRepository userRepository;
    private final LoginHistoryService history;
    private final AppProperties props;

    public SessionServiceImpl(UserSessionRepository repository, UserRepository userRepository,
                              LoginHistoryService history, AppProperties props) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.history = history;
        this.props = props;
    }

    @Override
    @Transactional
    public UserSession createSession(User user, ClientInfo client) {
        Instant now = Instant.now();
        int max = Math.max(1, props.session().maxConcurrent());

        List<UserSession> active = new ArrayList<>(repository.findActiveByUserId(user.getId(), now));
        active.removeIf(s -> isIdle(s, now));
        if (active.size() >= max) {
            active.sort(Comparator.comparing(UserSession::getLastActivityAt));
            int toRevoke = active.size() - max + 1;
            for (int i = 0; i < toRevoke; i++) {
                UserSession old = active.get(i);
                old.setRevokedAt(now);
                old.setRevokeReason("MAX_SESSIONS_EXCEEDED");
                repository.save(old);
            }
        }

        UserSession session = new UserSession();
        session.setSessionId(UUID.randomUUID().toString());
        session.setUser(user);
        session.setIpAddress(client != null ? client.ipAddress() : null);
        session.setUserAgent(client != null ? client.userAgent() : null);
        session.setDeviceLabel(DeviceInfo.describe(client != null ? client.userAgent() : null));
        session.setCreatedAt(now);
        session.setLastActivityAt(now);
        session.setExpiresAt(now.plus(props.session().absoluteTimeoutMinutes(), ChronoUnit.MINUTES));
        return repository.save(session);
    }

    @Override
    @Transactional
    public SessionCheckResult checkAndTouch(String sessionId, Long userId) {
        Optional<UserSession> found = repository.findBySessionId(sessionId);
        if (found.isEmpty() || !found.get().getUser().getId().equals(userId)) {
            return SessionCheckResult.NOT_FOUND;
        }
        UserSession session = found.get();
        Instant now = Instant.now();
        if (session.getRevokedAt() != null) {
            return SessionCheckResult.REVOKED;
        }
        if (!session.getExpiresAt().isAfter(now)) {
            return SessionCheckResult.EXPIRED;
        }
        if (isIdle(session, now)) {
            session.setRevokedAt(now);
            session.setRevokeReason("IDLE_TIMEOUT");
            repository.save(session);
            history.record(session.getUser(), null, SecurityEventType.SESSION_EXPIRED, false, null,
                    "Signed out after " + props.session().idleTimeoutMinutes() + " minutes of inactivity");
            return SessionCheckResult.IDLE_TIMEOUT;
        }
        if (Duration.between(session.getLastActivityAt(), now).getSeconds() >= TOUCH_INTERVAL_SECONDS) {
            session.setLastActivityAt(now);
            repository.save(session);
        }
        return SessionCheckResult.VALID;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SessionResponse> listActiveSessions(Long userId, String currentSessionId) {
        Instant now = Instant.now();
        return repository.findActiveByUserId(userId, now).stream()
                .filter(s -> !isIdle(s, now))
                .map(s -> AuthMapper.toSessionResponse(s, currentSessionId))
                .toList();
    }

    @Override
    @Transactional
    public void revokeSession(Long ownerUserId, String sessionId, String reason, ClientInfo client) {
        UserSession session = repository.findBySessionId(sessionId)
                .filter(s -> s.getUser().getId().equals(ownerUserId) && s.getRevokedAt() == null)
                .orElseThrow(() -> new ResourceNotFoundException("SESSION_NOT_FOUND",
                        "Session not found or already signed out."));
        session.setRevokedAt(Instant.now());
        session.setRevokeReason(reason);
        repository.save(session);
        history.record(session.getUser(), null, SecurityEventType.SESSION_REVOKED, true, client,
                "Device signed out: " + session.getDeviceLabel() + " (" + reason + ")");
    }

    @Override
    @Transactional
    public int revokeOtherSessions(Long userId, String exceptSessionId, String reason, ClientInfo client) {
        int count = revokeAndCount(userId, reason, exceptSessionId);
        if (count > 0) {
            history.record(userRepository.getReferenceById(userId), null, SecurityEventType.SESSION_REVOKED, true,
                    client, count + " session(s) signed out (" + reason + ")");
        }
        return count;
    }

    @Override
    @Transactional
    public void revokeAllForUser(Long userId, String reason, String exceptSessionId) {
        revokeAndCount(userId, reason, exceptSessionId);
    }

    @Override
    @Transactional
    public void revokeBySessionId(String sessionId, String reason) {
        repository.findBySessionId(sessionId).ifPresent(s -> {
            if (s.getRevokedAt() == null) {
                s.setRevokedAt(Instant.now());
                s.setRevokeReason(reason);
                repository.save(s);
            }
        });
    }

    private int revokeAndCount(Long userId, String reason, String exceptSessionId) {
        Instant now = Instant.now();
        if (exceptSessionId == null) {
            return repository.revokeAllForUser(userId, now, reason);
        }
        return repository.revokeOthersForUser(userId, exceptSessionId, now, reason);
    }

    private boolean isIdle(UserSession s, Instant now) {
        return now.isAfter(s.getLastActivityAt().plus(props.session().idleTimeoutMinutes(), ChronoUnit.MINUTES));
    }
}
