package com.evolvia.backend.auth.controller;

import com.evolvia.backend.auth.dto.LoginRequest;
import com.evolvia.backend.auth.dto.LoginResponse;
import com.evolvia.backend.auth.dto.RegisterRequest;
import com.evolvia.backend.auth.dto.RegisterResponse;
import com.evolvia.backend.auth.service.AuthService;
import com.evolvia.backend.auth.service.RefreshTokenService;
import com.evolvia.backend.common.exception.ForbiddenException;
import com.evolvia.backend.common.exception.UnauthorizedException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Thin REST controller for registration, login, refresh token rotation, and logout.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    public static final String REFRESH_COOKIE_NAME = "evolvia_refresh";
    private static final String REFRESH_COOKIE_PATH = "/api/v1/auth";

    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;
    private final boolean cookieSecure;
    private final String cookieSameSite;
    private final Set<String> allowedOrigins;

    public AuthController(
            AuthService authService,
            RefreshTokenService refreshTokenService,
            @Value("${app.cookie.secure:false}") boolean cookieSecure,
            @Value("${app.cookie.same-site:Lax}") String cookieSameSite,
            @Value("${app.cors.allowed-origins:http://localhost:5173}") String allowedOriginsCsv) {
        this.authService = authService;
        this.refreshTokenService = refreshTokenService;
        this.cookieSecure = cookieSecure;
        this.cookieSameSite = cookieSameSite;
        this.allowedOrigins = Arrays.stream(allowedOriginsCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .collect(Collectors.toSet());
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        RegisterResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthService.AuthSessionResult result = authService.login(request);
        ResponseCookie cookie = buildRefreshCookie(result.refreshToken(), refreshTokenService.getRefreshExpirySeconds());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(result.loginResponse());
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(HttpServletRequest request) {
        validateCsrfAndOrigin(request);
        String rawRefreshToken = extractRefreshCookie(request);
        try {
            AuthService.AuthSessionResult result = authService.refresh(rawRefreshToken);
            ResponseCookie rotated = buildRefreshCookie(result.refreshToken(), refreshTokenService.getRefreshExpirySeconds());
            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, rotated.toString())
                    .body(result.loginResponse());
        } catch (UnauthorizedException ex) {
            ResponseCookie cleared = buildRefreshCookie("", 0);
            throw new RefreshClearedException(ex, cleared);
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        validateCsrfAndOrigin(request);
        String rawRefreshToken = extractRefreshCookie(request);
        authService.logout(rawRefreshToken);
        ResponseCookie cleared = buildRefreshCookie("", 0);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cleared.toString())
                .build();
    }

    private void validateCsrfAndOrigin(HttpServletRequest request) {
        String secFetchSite = request.getHeader("Sec-Fetch-Site");
        if ("cross-site".equalsIgnoreCase(secFetchSite)) {
            throw new ForbiddenException("CSRF_REJECTED", "Cross-site cookie requests are not permitted");
        }

        String origin = request.getHeader("Origin");
        if (origin != null && !origin.isBlank() && !allowedOrigins.contains(origin.trim())) {
            throw new ForbiddenException("CSRF_ORIGIN_MISMATCH", "Origin is not allowed for cookie authentication");
        }

        String requestedWith = request.getHeader("X-Requested-With");
        if (!"XMLHttpRequest".equals(requestedWith)) {
            throw new ForbiddenException("CSRF_HEADER_MISSING", "Missing required anti-CSRF header");
        }
    }

    private ResponseCookie buildRefreshCookie(String value, long maxAgeSeconds) {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, value)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(cookieSameSite)
                .path(REFRESH_COOKIE_PATH)
                .maxAge(maxAgeSeconds)
                .build();
    }

    private String extractRefreshCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (REFRESH_COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    /**
     * Internal wrapper so {@link com.evolvia.backend.common.exception.GlobalExceptionHandler}
     * can attach the {@code Set-Cookie} clearing header on failed refresh attempts.
     */
    public static class RefreshClearedException extends RuntimeException {
        private final UnauthorizedException causeException;
        private final ResponseCookie clearedCookie;

        public RefreshClearedException(UnauthorizedException causeException, ResponseCookie clearedCookie) {
            super(causeException.getMessage(), causeException);
            this.causeException = causeException;
            this.clearedCookie = clearedCookie;
        }

        public UnauthorizedException getCauseException() {
            return causeException;
        }

        public ResponseCookie getClearedCookie() {
            return clearedCookie;
        }
    }
}
