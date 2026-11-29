package com.evolvia.backend.auth.service;

import com.evolvia.backend.user.entity.Role;
import com.evolvia.backend.user.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * Generates and validates HS256-signed JWT access tokens.
 *
 * <p>Security properties:
 * <ul>
 *   <li>Signing secret is injected from {@code JWT_SECRET} env var and must
 *       be at least 32 bytes (256 bits) for HS256.</li>
 *   <li>Validates signature, issuer ({@code evolvia-api}), and expiration.</li>
 *   <li>Short-lived tokens (default 1800s = 30 minutes).</li>
 * </ul>
 */
@Service
public class JwtService {

    private static final String ISSUER = "evolvia-api";
    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_ROLE = "role";

    private final SecretKey signingKey;
    private final long expirySeconds;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiry-seconds:1800}") long expirySeconds) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("app.jwt.secret must be at least 32 bytes for HS256");
        }
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirySeconds = expirySeconds;
    }

    public String generateToken(User user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(expirySeconds);

        return Jwts.builder()
                .issuer(ISSUER)
                .subject(user.getId().toString())
                .claim(CLAIM_EMAIL, user.getEmail())
                .claim(CLAIM_ROLE, user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Parses and validates the token, returning an {@link AuthenticatedUser}.
     *
     * @throws JwtException if the signature, issuer, or expiry is invalid
     */
    public AuthenticatedUser parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(ISSUER)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        UUID userId = UUID.fromString(claims.getSubject());
        String email = claims.get(CLAIM_EMAIL, String.class);
        Role role = Role.valueOf(claims.get(CLAIM_ROLE, String.class));

        return new AuthenticatedUser(userId, email, role);
    }

    public long getExpirySeconds() {
        return expirySeconds;
    }
}

