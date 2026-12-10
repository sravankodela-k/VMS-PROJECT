package com.example.potla_vms.auth.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.potla_vms.auth.entity.UserSession;

public interface UserSessionRepository extends JpaRepository<UserSession, Long> {

    Optional<UserSession> findBySessionId(String sessionId);

    @Query("select s from UserSession s where s.user.id = :userId and s.revokedAt is null "
            + "and s.expiresAt > :now order by s.lastActivityAt desc")
    List<UserSession> findActiveByUserId(@Param("userId") Long userId, @Param("now") Instant now);

    @Modifying
    @Query("update UserSession s set s.revokedAt = :now, s.revokeReason = :reason "
            + "where s.user.id = :userId and s.revokedAt is null")
    int revokeAllForUser(@Param("userId") Long userId, @Param("now") Instant now, @Param("reason") String reason);

    @Modifying
    @Query("update UserSession s set s.revokedAt = :now, s.revokeReason = :reason "
            + "where s.user.id = :userId and s.revokedAt is null and s.sessionId <> :keepSessionId")
    int revokeOthersForUser(@Param("userId") Long userId, @Param("keepSessionId") String keepSessionId,
                            @Param("now") Instant now, @Param("reason") String reason);
}
