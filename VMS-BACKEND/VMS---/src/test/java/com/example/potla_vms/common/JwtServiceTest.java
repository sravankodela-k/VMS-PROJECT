package com.example.potla_vms.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.example.potla_vms.common.config.AppProperties;
import com.example.potla_vms.common.security.JwtService;
import com.example.potla_vms.support.TestFixtures;

import io.jsonwebtoken.JwtException;

class JwtServiceTest {

    private final JwtService jwt = new JwtService(TestFixtures.props());

    @Test
    void tokenRoundTripKeepsUserAndSession() {
        String token = jwt.generateToken(42L, "session-abc", Instant.now().plus(1, ChronoUnit.HOURS));
        JwtService.TokenClaims claims = jwt.parse(token);
        assertEquals(42L, claims.userId());
        assertEquals("session-abc", claims.sessionId());
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwt.generateToken(1L, "s", Instant.now().plus(1, ChronoUnit.HOURS));
        String tampered = token.substring(0, token.length() - 3) + (token.endsWith("AAA") ? "BBB" : "AAA");
        assertThrows(JwtException.class, () -> jwt.parse(tampered));
    }

    @Test
    void expiredTokenIsRejected() {
        String token = jwt.generateToken(1L, "s", Instant.now().minus(1, ChronoUnit.MINUTES));
        assertThrows(JwtException.class, () -> jwt.parse(token));
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        AppProperties other = new AppProperties(new AppProperties.Jwt("another-secret-key-that-is-also-32-chars-long!!", "vms-test"),
                null, null, null, null, null, new AppProperties.Cors(List.of()), null, null, null, null, "x");
        String foreign = new JwtService(other).generateToken(1L, "s", Instant.now().plus(1, ChronoUnit.HOURS));
        assertThrows(JwtException.class, () -> jwt.parse(foreign));
    }

    @Test
    void shortSecretIsRefused() {
        AppProperties shortSecret = new AppProperties(new AppProperties.Jwt("too-short", "vms"),
                null, null, null, null, null, null, null, null, null, null, "x");
        assertThrows(IllegalStateException.class, () -> new JwtService(shortSecret));
    }

    @Test
    void blankSecretGeneratesAWorkingTemporaryKey() {
        AppProperties blank = new AppProperties(new AppProperties.Jwt("", "vms"),
                null, null, null, null, null, null, null, null, null, null, "x");
        JwtService service = new JwtService(blank);
        String token = service.generateToken(7L, "s", Instant.now().plus(1, ChronoUnit.HOURS));
        assertNotNull(token);
        assertEquals(7L, service.parse(token).userId());
    }
}
