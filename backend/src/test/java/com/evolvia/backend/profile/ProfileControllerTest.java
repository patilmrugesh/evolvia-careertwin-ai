package com.evolvia.backend.profile;

import com.evolvia.backend.profile.repository.StudentProfileRepository;
import com.evolvia.backend.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StudentProfileRepository profileRepository;

    @Autowired
    private com.evolvia.backend.auth.repository.RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        profileRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("GET /api/v1/profile returns 404 before profile is created")
    void getProfile_beforeCreation_returns404() throws Exception {
        String token = registerAndLogin("newstudent@evolvia.edu", "StrongPassword123!");

        mockMvc.perform(get("/api/v1/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
    }

    @Test
    @DisplayName("PUT /api/v1/profile creates and updates student profile without exposing passwordHash")
    void upsertProfile_createAndUpdate_success() throws Exception {
        String token = registerAndLogin("alice@evolvia.edu", "StrongPassword123!");

        String createBody = objectMapper.writeValueAsString(Map.of(
                "fullName", "Alice Sharma",
                "college", "NIT Pune",
                "branch", "Computer Engineering",
                "academicYear", 3,
                "interests", List.of("Backend Engineering", "Distributed Systems", "backend engineering"),
                "selfReportedSkills", List.of("Java", "SQL", "Git"),
                "goals", "Become a backend software engineer at a product company."
        ));

        MvcResult createResult = mockMvc.perform(put("/api/v1/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").isNotEmpty())
                .andExpect(jsonPath("$.fullName").value("Alice Sharma"))
                .andExpect(jsonPath("$.college").value("NIT Pune"))
                .andExpect(jsonPath("$.branch").value("Computer Engineering"))
                .andExpect(jsonPath("$.academicYear").value(3))
                .andExpect(jsonPath("$.interests", hasSize(2)))
                .andExpect(jsonPath("$.selfReportedSkills", hasSize(3)))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty())
                .andExpect(content().string(not(containsString("passwordHash"))))
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        String createdAt = createdJson.get("createdAt").asText();

        // Update profile
        String updateBody = objectMapper.writeValueAsString(Map.of(
                "fullName", "Alice Sharma",
                "college", "NIT Pune",
                "branch", "Computer Engineering",
                "academicYear", 4,
                "interests", List.of("Full Stack Development"),
                "selfReportedSkills", List.of("Java", "Spring Boot", "React"),
                "goals", "Target senior-ready backend/full-stack roles."
        ));

        MvcResult updateResult = mockMvc.perform(put("/api/v1/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.academicYear").value(4))
                .andExpect(jsonPath("$.selfReportedSkills[1]").value("Spring Boot"))
                .andReturn();

        JsonNode updatedJson = objectMapper.readTree(updateResult.getResponse().getContentAsString());
        assertEquals(
                java.time.Instant.parse(createdAt).truncatedTo(java.time.temporal.ChronoUnit.MICROS),
                java.time.Instant.parse(updatedJson.get("createdAt").asText()).truncatedTo(java.time.temporal.ChronoUnit.MICROS)
        );

        // Verify GET returns updated profile
        mockMvc.perform(get("/api/v1/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.academicYear").value(4))
                .andExpect(jsonPath("$.goals").value("Target senior-ready backend/full-stack roles."));
    }

    @Test
    @DisplayName("Profile ownership isolation: Student B cannot read or overwrite Student A's profile")
    void profile_ownershipEnforced() throws Exception {
        String tokenA = registerAndLogin("studenta@evolvia.edu", "StrongPassword123!");
        String tokenB = registerAndLogin("studentb@evolvia.edu", "StrongPassword123!");

        String profileA = objectMapper.writeValueAsString(Map.of(
                "fullName", "Student A",
                "college", "College A",
                "branch", "CS",
                "academicYear", 2,
                "interests", List.of("AI"),
                "selfReportedSkills", List.of("Python"),
                "goals", "Goal A"
        ));

        MvcResult resA = mockMvc.perform(put("/api/v1/profile")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileA))
                .andExpect(status().isOk())
                .andReturn();

        String userIdA = objectMapper.readTree(resA.getResponse().getContentAsString()).get("userId").asText();

        // Student B has no profile yet -> 404 (cannot see Student A's profile)
        mockMvc.perform(get("/api/v1/profile")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Even if Student B sends userIdA in body, server derives userId from token
        String spoofAttempt = objectMapper.writeValueAsString(Map.of(
                "userId", userIdA,
                "fullName", "Student B",
                "college", "College B",
                "branch", "IT",
                "academicYear", 3,
                "interests", List.of("Data"),
                "selfReportedSkills", List.of("SQL"),
                "goals", "Goal B"
        ));

        MvcResult resB = mockMvc.perform(put("/api/v1/profile")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(spoofAttempt))
                .andExpect(status().isOk())
                .andReturn();

        String userIdB = objectMapper.readTree(resB.getResponse().getContentAsString()).get("userId").asText();
        assertNotEquals(userIdA, userIdB);

        // Student A's profile remains untouched
        mockMvc.perform(get("/api/v1/profile")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Student A"));
    }

    @Test
    @DisplayName("PUT /api/v1/profile rejects invalid academicYear and empty required fields")
    void upsertProfile_invalidInput_returns400() throws Exception {
        String token = registerAndLogin("val@evolvia.edu", "StrongPassword123!");

        String invalidBody = objectMapper.writeValueAsString(Map.of(
                "fullName", "",
                "college", "MIT",
                "branch", "CS",
                "academicYear", 9,
                "interests", List.of("AI"),
                "selfReportedSkills", List.of("Java"),
                "goals", "Learn"
        ));

        mockMvc.perform(put("/api/v1/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.fieldErrors.academicYear").exists());
    }

    private String registerAndLogin(String email, String password) throws Exception {
        String regBody = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regBody))
                .andExpect(status().isCreated());

        String loginBody = objectMapper.writeValueAsString(Map.of("email", email, "password", password));
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("accessToken").asText();
    }
}

