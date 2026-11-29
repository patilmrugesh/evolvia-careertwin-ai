package com.evolvia.backend.auth.service;

import com.evolvia.backend.auth.dto.LoginRequest;
import com.evolvia.backend.auth.dto.LoginResponse;
import com.evolvia.backend.auth.dto.RegisterRequest;
import com.evolvia.backend.auth.dto.RegisterResponse;
import com.evolvia.backend.common.exception.ConflictException;
import com.evolvia.backend.common.exception.ForbiddenException;
import com.evolvia.backend.common.exception.UnauthorizedException;
import com.evolvia.backend.user.entity.Role;
import com.evolvia.backend.user.entity.User;
import com.evolvia.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Handles student registration, credential authentication, refresh rotation, and logout.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        if (request.role() != null && !request.role().trim().isEmpty()) {
            if (!Role.STUDENT.name().equalsIgnoreCase(request.role().trim())) {
                throw new ForbiddenException(
                        "PRIVILEGED_ROLE_NOT_ALLOWED",
                        "Public registration is restricted to STUDENT accounts"
                );
            }
        }

        validateUtf8PasswordBytes(request.password());

        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("EMAIL_ALREADY_EXISTS", "An account with this email already exists");
        }

        User user = User.builder()
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(Role.STUDENT)
                .build();

        User saved = userRepository.save(user);
        return new RegisterResponse(saved.getId(), saved.getEmail(), saved.getRole());
    }

    @Transactional
    public AuthSessionResult login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> {
                    log.warn("Security event: failed login attempt (unknown account)");
                    return new UnauthorizedException("INVALID_CREDENTIALS", "Invalid email or password");
                });

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            log.warn("Security event: failed login attempt for userId={}", user.getId());
            throw new UnauthorizedException("INVALID_CREDENTIALS", "Invalid email or password");
        }

        String accessToken = jwtService.generateToken(user);
        String refreshToken = refreshTokenService.issueInitialToken(user);
        LoginResponse response = new LoginResponse(accessToken, "Bearer", jwtService.getExpirySeconds(), user.getEmail());
        return new AuthSessionResult(response, refreshToken);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthSessionResult refresh(String rawRefreshToken) {
        RefreshTokenService.RotatedSession rotated = refreshTokenService.rotateToken(rawRefreshToken);
        User user = rotated.user();
        String accessToken = jwtService.generateToken(user);
        LoginResponse response = new LoginResponse(accessToken, "Bearer", jwtService.getExpirySeconds(), user.getEmail());
        return new AuthSessionResult(response, rotated.newRawRefreshToken());
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenService.revokeByRawToken(rawRefreshToken);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void validateUtf8PasswordBytes(String password) {
        int byteLength = password.getBytes(StandardCharsets.UTF_8).length;
        if (byteLength > BCRYPT_MAX_BYTES) {
            throw new IllegalArgumentException("Password must not exceed 72 UTF-8 bytes");
        }
    }

    public record AuthSessionResult(LoginResponse loginResponse, String refreshToken) {}
}
