package com.solveon.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.solveon.dto.auth.LoginRequest;
import com.solveon.dto.auth.RegisterRequest;
import com.solveon.dto.discussion.ChatMessageDto.SendChatRequest;
import com.solveon.dto.problem.CreateProblemRequest;
import com.solveon.dto.solution.CreateSolutionRequest;
import com.solveon.entity.ContextType;
import com.solveon.entity.ProblemDifficulty;
import com.solveon.entity.Role;
import com.solveon.entity.RoleName;
import com.solveon.entity.User;
import com.solveon.repository.RoleRepository;
import com.solveon.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SolveonWorkflowIntegrationTest {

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
    void fullCommunityWorkflow_endToEnd() throws Exception {
        // 1. Register problem owner ("alice_owner")
        RegisterRequest aliceReg = new RegisterRequest(
                "alice_owner", "alice@solveon.dev", "StrongPass123!", "Alice Owner", "Java, Spring Boot"
        );
        MvcResult aliceRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(aliceReg)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.user.passwordHash").doesNotExist())
                .andReturn();

        String aliceToken = extractData(aliceRes).get("token").asText();

        // Register solver ("bob_solver") and login
        RegisterRequest bobReg = new RegisterRequest(
                "bob_solver", "bob@solveon.dev", "StrongPass123!", "Bob Solver", "Java, PostgreSQL"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bobReg)))
                .andExpect(status().isCreated());

        // 2. Log in as bob_solver
        MvcResult bobLoginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("bob_solver", "StrongPass123!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.username").value("bob_solver"))
                .andReturn();

        String bobToken = extractData(bobLoginRes).get("token").asText();

        // Authorization check: standard user cannot access /api/admin/stats
        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden());

        // 3. Alice creates a problem with AI auto-triage enabled
        CreateProblemRequest problemReq = new CreateProblemRequest(
                "Spring Boot WebSocket JWT Validation Fails",
                "When connecting via STOMP over SockJS, how do we validate JWT tokens in the ChannelInterceptor cleanly?",
                "accessor.getFirstNativeHeader(\"Authorization\")",
                "Java",
                ContextType.CODE,
                "tech",
                ProblemDifficulty.MEDIUM,
                1L,
                List.of("java", "websocket"),
                true,
                null,
                true
        );

        MvcResult probRes = mockMvc.perform(post("/api/problems")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(problemReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("AI_DRAFTED"))
                .andExpect(jsonPath("$.data.domain.slug").value("tech"))
                .andReturn();

        long problemId = extractData(probRes).get("id").asLong();

        // Semantic similar problems endpoint check
        mockMvc.perform(get("/api/problems/similar")
                        .param("q", "WebSocket JWT STOMP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(problemId));

        // Verify AI draft solution as Bob (+10 rep)
        MvcResult solsListRes = mockMvc.perform(get("/api/problems/" + problemId + "/solutions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].authorType").value("AI_AGENT"))
                .andReturn();
        long aiSolutionId = extractData(solsListRes).get(0).get("id").asLong();

        mockMvc.perform(post("/api/solutions/" + aiSolutionId + "/verify")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isAiVerified").value(true));

        // 4. Bob submits a solution
        CreateSolutionRequest solReq = new CreateSolutionRequest(
                "Implement ChannelInterceptor#preSend and authenticate on StompCommand.CONNECT using JwtService.",
                "if (StompCommand.CONNECT.equals(accessor.getCommand())) { ... }",
                "Java"
        );
        MvcResult solRes = mockMvc.perform(post("/api/problems/" + problemId + "/solutions")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(solReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.author.username").value("bob_solver"))
                .andReturn();

        long solutionId = extractData(solRes).get("id").asLong();

        // 5. Exchange live discussion messages & @solveon AI Co-Pilot mention
        mockMvc.perform(post("/api/problems/" + problemId + "/messages")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SendChatRequest("@solveon summarize the interceptor steps!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").value("@solveon summarize the interceptor steps!"));

        mockMvc.perform(get("/api/problems/" + problemId + "/messages")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].senderUsername").value("bob_solver"))
                .andExpect(jsonPath("$.data[1].messageType").value("AI_RESPONSE"));

        // 6. Alice upvotes Bob's solution (+2 rep); Bob cannot upvote his own solution
        mockMvc.perform(post("/api/solutions/" + solutionId + "/vote")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/solutions/" + solutionId + "/vote")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.upvoteCount").value(1));

        // 7. Non-owner (Bob) cannot accept solution (403); owner (Alice) accepts -> SOLVED
        mockMvc.perform(post("/api/solutions/" + solutionId + "/accept")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/solutions/" + solutionId + "/accept")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isAccepted").value(true));

        mockMvc.perform(get("/api/problems/" + problemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SOLVED"));

        // 8. Verify reputation points: Bob = +10 (AI verify) + 2 (upvote) + 20 (accepted) = 32; Alice = +5 (problem solved)
        mockMvc.perform(get("/api/users/profile/bob_solver"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reputationPoints").value(32));

        mockMvc.perform(get("/api/users/profile/alice_owner"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reputationPoints").value(5));

        // 9. Verify notifications for Bob (upvote + accepted) and Alice (new solution + new message)
        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count").value(2));

        mockMvc.perform(patch("/api/notifications/read-all")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.count").value(0));

        // Admin RBAC check
        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN).orElseThrow();
        User admin = new User();
        admin.setUsername("test_admin");
        admin.setEmail("testadmin@solveon.dev");
        admin.setPasswordHash(passwordEncoder.encode("AdminPass123!"));
        admin.getRoles().add(adminRole);
        userRepository.save(admin);

        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("test_admin", "AdminPass123!"))))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = extractData(adminLogin).get("token").asText();

        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.solvedProblems").value(1));
    }

    private JsonNode extractData(MvcResult res) throws Exception {
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        assertThat(root.get("success").asBoolean()).isTrue();
        return root.get("data");
    }
}
