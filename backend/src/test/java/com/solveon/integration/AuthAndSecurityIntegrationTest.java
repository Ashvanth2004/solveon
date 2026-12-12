package com.solveon.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.solveon.dto.admin.CreateReportRequest;
import com.solveon.dto.admin.CreateReportRequest.ResolveReportRequest;
import com.solveon.dto.admin.CreateReportRequest.SuspendUserRequest;
import com.solveon.dto.auth.LoginRequest;
import com.solveon.dto.auth.RegisterRequest;
import com.solveon.dto.problem.CreateProblemRequest;
import com.solveon.dto.problem.UpdateProblemRequest;
import com.solveon.entity.*;
import com.solveon.repository.RoleRepository;
import com.solveon.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void authenticationValidation_andSuspendedUserEnforcement() throws Exception {
        // Unauthenticated protected requests return 401
        mockMvc.perform(get("/api/problems/my"))
                .andExpect(status().isUnauthorized());

        // Register user
        RegisterRequest reg = new RegisterRequest(
                "sec_user1", "sec1@solveon.dev", "StrongPass123!", "Security User", "Java"
        );
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode regData = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("data");
        String userToken = regData.get("token").asText();
        long userId = regData.get("user").get("id").asLong();

        // Duplicate username returns 409 Conflict
        RegisterRequest dupUser = new RegisterRequest(
                "sec_user1", "other@solveon.dev", "StrongPass123!", "Dup", "Java"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dupUser)))
                .andExpect(status().isConflict());

        // Wrong password returns 401 Unauthorized
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("sec_user1", "WrongPass123!"))))
                .andExpect(status().isUnauthorized());

        // Create admin user
        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN).orElseThrow();
        User admin = new User();
        admin.setUsername("sec_admin");
        admin.setEmail("secadmin@solveon.dev");
        admin.setPasswordHash(passwordEncoder.encode("AdminPass123!"));
        admin.getRoles().add(adminRole);
        userRepository.save(admin);

        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("sec_admin", "AdminPass123!"))))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString())
                .get("data").get("token").asText();

        // Suspend sec_user1
        mockMvc.perform(patch("/api/admin/users/" + userId + "/suspend")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SuspendUserRequest(true, "Spam"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isSuspended").value(true));

        // Suspended user cannot log in (403)
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("sec_user1", "StrongPass123!"))))
                .andExpect(status().isForbidden());

        // Suspended user's existing JWT is rejected on protected endpoint (401)
        mockMvc.perform(get("/api/problems/my")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void attachmentMagicBytes_andOwnershipAndModeration() throws Exception {
        RegisterRequest authorReg = new RegisterRequest(
                "att_author", "att_author@solveon.dev", "StrongPass123!", "Author", "React"
        );
        MvcResult authorRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(authorReg)))
                .andExpect(status().isCreated())
                .andReturn();
        String authorToken = objectMapper.readTree(authorRes.getResponse().getContentAsString())
                .get("data").get("token").asText();

        RegisterRequest otherReg = new RegisterRequest(
                "att_other", "att_other@solveon.dev", "StrongPass123!", "Other", "Go"
        );
        MvcResult otherRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(otherReg)))
                .andExpect(status().isCreated())
                .andReturn();
        String otherToken = objectMapper.readTree(otherRes.getResponse().getContentAsString())
                .get("data").get("token").asText();

        // Spoofed PNG (plain text bytes) must be rejected
        MockMultipartFile spoofedPng = new MockMultipartFile(
                "file", "fake.png", "image/png", "not-actually-a-png-header".getBytes()
        );
        mockMvc.perform(multipart("/api/attachments/upload")
                        .file(spoofedPng)
                        .header("Authorization", "Bearer " + authorToken))
                .andExpect(status().isBadRequest());

        // Valid PNG magic header succeeds
        byte[] validPngBytes = new byte[]{
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52
        };
        MockMultipartFile validPng = new MockMultipartFile(
                "file", "screenshot.png", "image/png", validPngBytes
        );
        MvcResult uploadRes = mockMvc.perform(multipart("/api/attachments/upload")
                        .file(validPng)
                        .header("Authorization", "Bearer " + authorToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.fileName").value("screenshot.png"))
                .andReturn();
        long attId = objectMapper.readTree(uploadRes.getResponse().getContentAsString())
                .get("data").get("id").asLong();

        // Author publishes problem with attachment
        CreateProblemRequest probReq = new CreateProblemRequest(
                "CSS Grid Overflow With Minmax Columns",
                "Grid items overflow container horizontally when min-width is not set to zero.",
                ".grid { display: grid; }",
                "CSS",
                ContextType.CODE,
                "tech",
                ProblemDifficulty.EASY,
                2L,
                List.of("css", "frontend"),
                false,
                List.of(attId),
                false
        );
        MvcResult probRes = mockMvc.perform(post("/api/problems")
                        .header("Authorization", "Bearer " + authorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(probReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.attachments[0].id").value(attId))
                .andReturn();
        long problemId = objectMapper.readTree(probRes.getResponse().getContentAsString())
                .get("data").get("id").asLong();

        // Non-owner cannot edit or delete problem (403)
        UpdateProblemRequest editReq = new UpdateProblemRequest(
                "Hijacked Title", null, null, null, null, null, null, null, null, null, null
        );
        mockMvc.perform(put("/api/problems/" + problemId)
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(editReq)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/problems/" + problemId)
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden());

        // Report problem & resolve via admin
        CreateReportRequest reportReq = new CreateReportRequest(
                ReportTargetType.PROBLEM, problemId, "Off-topic test report", "Moderation workflow test"
        );
        MvcResult repRes = mockMvc.perform(post("/api/reports")
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reportReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long reportId = objectMapper.readTree(repRes.getResponse().getContentAsString())
                .get("data").get("id").asLong();

        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN).orElseThrow();
        User admin = new User();
        admin.setUsername("mod_admin");
        admin.setEmail("modadmin@solveon.dev");
        admin.setPasswordHash(passwordEncoder.encode("AdminPass123!"));
        admin.getRoles().add(adminRole);
        userRepository.save(admin);

        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("mod_admin", "AdminPass123!"))))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString())
                .get("data").get("token").asText();

        mockMvc.perform(patch("/api/admin/reports/" + reportId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ResolveReportRequest(ReportStatus.DISMISSED, "Valid technical question")
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DISMISSED"));
    }
}
