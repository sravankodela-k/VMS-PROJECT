package com.example.potla_vms.common.security;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

import javax.crypto.SecretKey;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.example.potla_vms.common.config.AppProperties;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/** Creates and validates signed JWT access tokens. The token's "jti" is the server-side session id. */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    public record TokenClaims(Long userId, String sessionId) {
    }

    private final SecretKey key;
    private final String issuer;

    public JwtService(AppProperties props) {
        String secret = props.jwt().secret();
        if (secret == null || secret.isBlank()) {
            byte[] random = new byte[48];
            new SecureRandom().nextBytes(random);
            secret = Base64.getEncoder().encodeToString(random);
            log.warn("JWT_SECRET is not set: a temporary signing key was generated. "
                    + "All sessions become invalid when the server restarts. Set JWT_SECRET for stable sessions.");
        }
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret (JWT_SECRET) must be at least 32 characters long");
        }
        this.key = Keys.hmacShaKeyFor(keyBytes);
        this.issuer = props.jwt().issuer();
    }

    public String generateToken(Long userId, String sessionId, Instant expiresAt) {
        return Jwts.builder()
                .issuer(issuer)
                .subject(String.valueOf(userId))
                .id(sessionId)
                .issuedAt(new Date())
                .expiration(Date.from(expiresAt))
                .signWith(key)
                .compact();
    }

    /** @throws JwtException if the token is malformed, tampered with or expired */
    public TokenClaims parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        try {
            return new TokenClaims(Long.valueOf(claims.getSubject()), claims.getId());
        } catch (NumberFormatException e) {
            throw new JwtException("Invalid subject claim");
        }
    }
}
