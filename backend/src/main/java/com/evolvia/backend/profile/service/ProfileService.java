package com.evolvia.backend.profile.service;

import com.evolvia.backend.common.exception.ResourceNotFoundException;
import com.evolvia.backend.profile.dto.ProfileRequest;
import com.evolvia.backend.profile.dto.ProfileResponse;
import com.evolvia.backend.profile.entity.StudentProfile;
import com.evolvia.backend.profile.repository.StudentProfileRepository;
import com.evolvia.backend.user.entity.User;
import com.evolvia.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Business logic for student profile creation, retrieval, and updates.
 * Always scopes operations to the authenticated user's {@code userId}.
 */
@Service
@RequiredArgsConstructor
public class ProfileService {

    private final StudentProfileRepository profileRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public ProfileResponse getMyProfile(UUID userId) {
        StudentProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("PROFILE_NOT_FOUND", "Student profile has not been created yet"));
        return toResponse(profile);
    }

    @Transactional(readOnly = true)
    public java.util.Optional<ProfileResponse> findMyProfileOptional(UUID userId) {
        return profileRepository.findByUserId(userId).map(this::toResponse);
    }

    @Transactional
    public ProfileResponse upsertMyProfile(UUID userId, ProfileRequest request) {
        List<String> normalizedInterests = normalizeTags(request.interests());
        List<String> normalizedSkills = normalizeTags(request.selfReportedSkills());

        StudentProfile profile = profileRepository.findByUserId(userId)
                .orElseGet(() -> {
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "Authenticated user not found"));
                    return StudentProfile.builder()
                            .user(user)
                            .fullName(request.fullName().trim())
                            .college(request.college().trim())
                            .branch(request.branch().trim())
                            .academicYear(request.academicYear())
                            .interests(normalizedInterests)
                            .selfReportedSkills(normalizedSkills)
                            .goals(request.goals().trim())
                            .build();
                });

        if (profile.getUserId() != null) {
            profile.updateDetails(
                    request.fullName().trim(),
                    request.college().trim(),
                    request.branch().trim(),
                    request.academicYear(),
                    normalizedInterests,
                    normalizedSkills,
                    request.goals().trim()
            );
        }

        StudentProfile saved = profileRepository.saveAndFlush(profile);
        return toResponse(saved);
    }

    private List<String> normalizeTags(List<String> raw) {
        Map<String, String> deduped = new LinkedHashMap<>();
        for (String item : raw) {
            String trimmed = item.trim();
            if (!trimmed.isEmpty()) {
                deduped.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
            }
        }
        return List.copyOf(deduped.values());
    }

    private ProfileResponse toResponse(StudentProfile profile) {
        return new ProfileResponse(
                profile.getUserId(),
                profile.getFullName(),
                profile.getCollege(),
                profile.getBranch(),
                profile.getAcademicYear(),
                List.copyOf(profile.getInterests()),
                List.copyOf(profile.getSelfReportedSkills()),
                profile.getGoals(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}

