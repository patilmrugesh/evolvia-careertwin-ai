package com.evolvia.backend.auth.service;

import com.evolvia.backend.auth.entity.RefreshToken;
import com.evolvia.backend.auth.repository.RefreshTokenRepository;
import com.evolvia.backend.common.exception.UnauthorizedException;
import com.evolvia.backend.user.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

/**
 * Manages HttpOnly refresh token lifecycle: opaque 256-bit generation,
 * SHA-256 hash persistence, single-use rotation, family-wide reuse detection,
 * and server-side logout revocation.
 */
@Slf4j
@Service
public class RefreshTokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();

    private final RefreshTokenRepository refreshTokenRepository;
    private final long refreshExpirySeconds;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            @Value("${app.jwt.refresh-expiry-seconds:604800}") long refreshExpirySeconds) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshExpirySeconds = refreshExpirySeconds;
    }

    @Transactional
    public String issueInitialToken(User user) {
        String rawToken = generateRawToken();
        Instant now = Instant.now();
        RefreshToken entity = RefreshToken.builder()
                .id(UUID.randomUUID())
                .user(user)
                .tokenHash(hashToken(rawToken))
                .familyId(UUID.randomUUID())
                .expiresAt(now.plusSeconds(refreshExpirySeconds))
                .createdAt(now)
                .build();
        refreshTokenRepository.save(entity);
        return rawToken;
    }

    /**
     * Rotates a refresh token. Uses {@code noRollbackFor = UnauthorizedException.class}
     * so family-wide revocation on token reuse is persisted even when throwing 401.
     */
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public RotatedSession rotateToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new UnauthorizedException("MISSING_REFRESH_TOKEN", "Refresh token is required");
        }

        String hash = hashToken(rawToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHashForUpdate(hash)
                .orElseThrow(() -> new UnauthorizedException("INVALID_REFRESH_TOKEN", "Invalid refresh session"));

        Instant now = Instant.now();

        if (existing.isRevoked()) {
            log.warn("Security event: refresh token reuse detected for userId={} familyId={}",
                    existing.getUser().getId(), existing.getFamilyId());
            refreshTokenRepository.revokeFamily(existing.getFamilyId(), now);
            throw new UnauthorizedException("REFRESH_TOKEN_REUSED", "Session invalidated due to token reuse");
        }

        if (existing.isExpired(now)) {
            existing.revoke(now, null);
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("REFRESH_TOKEN_EXPIRED", "Refresh session has expired");
        }

        String nextRawToken = generateRawToken();
        UUID nextId = UUID.randomUUID();
        RefreshToken next = RefreshToken.builder()
                .id(nextId)
                .user(existing.getUser())
                .tokenHash(hashToken(nextRawToken))
                .familyId(existing.getFamilyId())
                .expiresAt(now.plusSeconds(refreshExpirySeconds))
                .createdAt(now)
                .build();

        existing.revoke(now, nextId);
        refreshTokenRepository.save(existing);
        refreshTokenRepository.save(next);

        return new RotatedSession(existing.getUser(), nextRawToken);
    }

    @Transactional
    public void revokeByRawToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        String hash = hashToken(rawToken);
        Optional<RefreshToken> found = refreshTokenRepository.findByTokenHashForUpdate(hash);
        found.ifPresent(token -> refreshTokenRepository.revokeFamily(token.getFamilyId(), Instant.now()));
    }

    public long getRefreshExpirySeconds() {
        return refreshExpirySeconds;
    }

    private String generateRawToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HEX.formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public record RotatedSession(User user, String newRawRefreshToken) {}
}

