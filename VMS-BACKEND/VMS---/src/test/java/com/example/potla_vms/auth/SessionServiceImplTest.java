package com.example.potla_vms.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.example.potla_vms.auth.entity.RoleNames;
import com.example.potla_vms.auth.entity.SecurityEventType;
import com.example.potla_vms.auth.entity.User;
import com.example.potla_vms.auth.entity.UserSession;
import com.example.potla_vms.auth.repository.UserRepository;
import com.example.potla_vms.auth.repository.UserSessionRepository;
import com.example.potla_vms.auth.service.LoginHistoryService;
import com.example.potla_vms.auth.service.SessionCheckResult;
import com.example.potla_vms.auth.service.impl.SessionServiceImpl;
import com.example.potla_vms.common.util.ClientInfo;
import com.example.potla_vms.support.TestFixtures;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SessionServiceImplTest {

    @Mock UserSessionRepository repository;
    @Mock UserRepository userRepository;
    @Mock LoginHistoryService history;

    private SessionServiceImpl service;
    private User user;

    @BeforeEach
    void setUp() {
        // props(): idle timeout 30 min, max 2 concurrent sessions
        service = new SessionServiceImpl(repository, userRepository, history, TestFixtures.props());
        user = TestFixtures.user(5, "u@vms.test", TestFixtures.role(2, RoleNames.ADMIN, true), "x");
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    private UserSession session(String id, Instant lastActivity) {
        UserSession s = new UserSession();
        s.setSessionId(id);
        s.setUser(user);
        s.setCreatedAt(lastActivity);
        s.setLastActivityAt(lastActivity);
        s.setExpiresAt(Instant.now().plus(5, ChronoUnit.HOURS));
        s.setDeviceLabel("Chrome on Windows");
        return s;
    }

    @Test
    void validSessionIsAcceptedAndActivityRefreshed() {
        UserSession s = session("a", Instant.now().minus(5, ChronoUnit.MINUTES));
        Instant before = s.getLastActivityAt();
        when(repository.findBySessionId("a")).thenReturn(Optional.of(s));
        assertEquals(SessionCheckResult.VALID, service.checkAndTouch("a", 5L));
        assertTrue(s.getLastActivityAt().isAfter(before));
    }

    @Test
    void unknownSessionOrWrongOwnerIsRejected() {
        when(repository.findBySessionId("missing")).thenReturn(Optional.empty());
        assertEquals(SessionCheckResult.NOT_FOUND, service.checkAndTouch("missing", 5L));

        when(repository.findBySessionId("a")).thenReturn(Optional.of(session("a", Instant.now())));
        assertEquals(SessionCheckResult.NOT_FOUND, service.checkAndTouch("a", 999L));
    }

    @Test
    void revokedSessionIsRejected() {
        UserSession s = session("a", Instant.now());
        s.setRevokedAt(Instant.now());
        when(repository.findBySessionId("a")).thenReturn(Optional.of(s));
        assertEquals(SessionCheckResult.REVOKED, service.checkAndTouch("a", 5L));
    }

    @Test
    void absolutelyExpiredSessionIsRejected() {
        UserSession s = session("a", Instant.now());
        s.setExpiresAt(Instant.now().minus(1, ChronoUnit.MINUTES));
        when(repository.findBySessionId("a")).thenReturn(Optional.of(s));
        assertEquals(SessionCheckResult.EXPIRED, service.checkAndTouch("a", 5L));
    }

    @Test
    void idleSessionTimesOutIsRevokedAndLogged() {
        UserSession s = session("a", Instant.now().minus(31, ChronoUnit.MINUTES));
        when(repository.findBySessionId("a")).thenReturn(Optional.of(s));
        assertEquals(SessionCheckResult.IDLE_TIMEOUT, service.checkAndTouch("a", 5L));
        assertNotNull(s.getRevokedAt());
        assertEquals("IDLE_TIMEOUT", s.getRevokeReason());
        verify(history).record(eq(user), eq(null), eq(SecurityEventType.SESSION_EXPIRED), eq(false), eq(null), any());
    }

    @Test
    void creatingASessionBeyondTheDeviceLimitSignsOutTheOldest() {
        UserSession oldest = session("old", Instant.now().minus(20, ChronoUnit.MINUTES));
        UserSession newer = session("new", Instant.now().minus(2, ChronoUnit.MINUTES));
        when(repository.findActiveByUserId(eq(5L), any())).thenReturn(List.of(newer, oldest));

        UserSession created = service.createSession(user, new ClientInfo("1.2.3.4",
                "Mozilla/5.0 (Windows NT 10.0) AppleWebKit/537.36 Chrome/120.0 Safari/537.36"));

        assertNotNull(oldest.getRevokedAt());
        assertEquals("MAX_SESSIONS_EXCEEDED", oldest.getRevokeReason());
        assertNull(newer.getRevokedAt());
        assertEquals("Chrome on Windows", created.getDeviceLabel());
        assertNotNull(created.getSessionId());
        assertTrue(created.getExpiresAt().isAfter(Instant.now().plus(7, ChronoUnit.HOURS)));
    }

    @Test
    void listingHidesIdleSessionsAndMarksTheCurrentOne() {
        UserSession active = session("cur", Instant.now());
        UserSession idle = session("idle", Instant.now().minus(2, ChronoUnit.HOURS));
        when(repository.findActiveByUserId(eq(5L), any())).thenReturn(List.of(active, idle));
        var result = service.listActiveSessions(5L, "cur");
        assertEquals(1, result.size());
        assertTrue(result.get(0).current());
    }
}
