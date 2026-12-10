package com.example.potla_vms.auth.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.potla_vms.auth.entity.PasswordResetToken;
import com.example.potla_vms.auth.entity.TokenPurpose;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByTokenHashAndPurpose(String tokenHash, TokenPurpose purpose);

    Optional<PasswordResetToken> findByChallengeIdAndPurpose(String challengeId, TokenPurpose purpose);

    /** Invalidates earlier unused tokens of the same purpose so only the newest one works. */
    @Modifying
    @Query("update PasswordResetToken t set t.usedAt = :now "
            + "where t.user.id = :userId and t.purpose = :purpose and t.usedAt is null")
    int invalidateUnused(@Param("userId") Long userId, @Param("purpose") TokenPurpose purpose,
                         @Param("now") Instant now);
}
