package com.evolvia.backend.profile.controller;

import com.evolvia.backend.auth.service.AuthenticatedUser;
import com.evolvia.backend.profile.dto.ProfileRequest;
import com.evolvia.backend.profile.dto.ProfileResponse;
import com.evolvia.backend.profile.service.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Thin REST controller for the authenticated student's own profile.
 * Ownership is enforced by deriving {@code userId} strictly from
 * {@link AuthenticationPrincipal}.
 */
@RestController
@RequestMapping("/api/v1/profile")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    public ResponseEntity<ProfileResponse> getProfile(@AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(profileService.getMyProfile(principal.userId()));
    }

    @PutMapping
    public ResponseEntity<ProfileResponse> upsertProfile(@AuthenticationPrincipal AuthenticatedUser principal,
                                                         @Valid @RequestBody ProfileRequest request) {
        return ResponseEntity.ok(profileService.upsertMyProfile(principal.userId(), request));
    }
}

