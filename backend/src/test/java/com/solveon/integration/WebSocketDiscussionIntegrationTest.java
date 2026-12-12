package com.solveon.integration;

import com.solveon.dto.discussion.ChatMessageDto;
import com.solveon.dto.discussion.PresenceEventDto;
import com.solveon.entity.*;
import com.solveon.repository.MessageRepository;
import com.solveon.repository.ProblemRepository;
import com.solveon.repository.RoleRepository;
import com.solveon.repository.UserRepository;
import com.solveon.security.JwtService;
import com.solveon.security.UserPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class WebSocketDiscussionIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private ProblemRepository problemRepository;
    @Autowired
    private MessageRepository messageRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtService jwtService;

    @Test
    void stompConnection_requiresJwt_andDeliversRealTimeMessagesAndPresence() throws Exception {
        Role userRole = roleRepository.findByName(RoleName.ROLE_USER).orElseThrow();
        User wsUser = new User();
        wsUser.setUsername("ws_tester");
        wsUser.setEmail("wstester@solveon.dev");
        wsUser.setPasswordHash(passwordEncoder.encode("StrongPass123!"));
        wsUser.getRoles().add(userRole);
        wsUser = userRepository.save(wsUser);

        Problem problem = new Problem();
        problem.setTitle("Live WebSocket STOMP Verification Problem");
        problem.setSlug("live-ws-stomp-verification");
        problem.setDescription("Verifying live STOMP message delivery and PostgreSQL persistence.");
        problem.setDifficulty(ProblemDifficulty.MEDIUM);
        problem.setStatus(ProblemStatus.OPEN);
        problem.setAuthor(wsUser);
        problem = problemRepository.save(problem);
        long problemId = problem.getId();

        WebSocketStompClient stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.getObjectMapper().findAndRegisterModules();
        stompClient.setMessageConverter(converter);

        String wsUrl = "ws://localhost:" + port + "/ws-native";

        // 1. Unauthenticated STOMP CONNECT without Authorization header must fail
        assertThatThrownBy(() -> stompClient.connectAsync(
                wsUrl,
                new StompSessionHandlerAdapter() {}
        ).get(5, TimeUnit.SECONDS)).isInstanceOf(Exception.class);

        // 2. Authenticated STOMP CONNECT with JWT succeeds
        String token = jwtService.generateToken(UserPrincipal.from(wsUser));
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", "Bearer " + token);

        StompSession session = stompClient.connectAsync(
                wsUrl,
                new WebSocketHttpHeaders(),
                connectHeaders,
                new StompSessionHandlerAdapter() {}
        ).get(5, TimeUnit.SECONDS);

        CompletableFuture<PresenceEventDto> presenceFuture = new CompletableFuture<>();
        CompletableFuture<ChatMessageDto> chatFuture = new CompletableFuture<>();

        session.subscribe("/topic/problems/" + problemId + "/presence", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return PresenceEventDto.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                if (payload instanceof PresenceEventDto evt && "JOIN".equals(evt.eventType())) {
                    presenceFuture.complete(evt);
                }
            }
        });

        session.subscribe("/topic/problems/" + problemId, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return ChatMessageDto.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                if (payload instanceof ChatMessageDto msg && msg.messageType() == MessageType.CHAT) {
                    chatFuture.complete(msg);
                }
            }
        });

        // Wait briefly for broker subscriptions to register before publishing
        Thread.sleep(200);

        session.send("/app/problems/" + problemId + "/join", Map.of());
        PresenceEventDto presence = presenceFuture.get(5, TimeUnit.SECONDS);
        assertThat(presence.onlineUsers()).extracting("username").contains("ws_tester");

        session.send("/app/problems/" + problemId + "/chat", Map.of("content", "Hello from STOMP integration test!"));
        ChatMessageDto delivered = chatFuture.get(5, TimeUnit.SECONDS);
        assertThat(delivered.content()).isEqualTo("Hello from STOMP integration test!");
        assertThat(delivered.senderUsername()).isEqualTo("ws_tester");

        List<Message> persisted = messageRepository.findTop100ByProblemIdOrderByCreatedAtAsc(problemId);
        assertThat(persisted).hasSize(1);
        assertThat(persisted.get(0).getContent()).isEqualTo("Hello from STOMP integration test!");

        session.disconnect();
        stompClient.stop();
    }
}
