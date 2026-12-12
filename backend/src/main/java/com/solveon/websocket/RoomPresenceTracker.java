package com.solveon.websocket;

import com.solveon.dto.discussion.ChatMessageDto;
import com.solveon.dto.discussion.PresenceEventDto;
import com.solveon.dto.user.UserSummaryDto;
import com.solveon.entity.MessageType;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RoomPresenceTracker {

    private final Map<Long, Map<String, UserSummaryDto>> roomParticipants = new ConcurrentHashMap<>();
    private final Map<String, Set<Long>> sessionRooms = new ConcurrentHashMap<>();
    private final SimpMessagingTemplate messagingTemplate;

    public RoomPresenceTracker(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public List<UserSummaryDto> joinRoom(Long problemId, String sessionId, UserSummaryDto user) {
        roomParticipants
                .computeIfAbsent(problemId, id -> new ConcurrentHashMap<>())
                .put(sessionId, user);
        sessionRooms
                .computeIfAbsent(sessionId, s -> ConcurrentHashMap.newKeySet())
                .add(problemId);
        return getOnlineUsers(problemId);
    }

    public List<UserSummaryDto> leaveRoom(Long problemId, String sessionId) {
        Map<String, UserSummaryDto> users = roomParticipants.get(problemId);
        if (users != null) {
            users.remove(sessionId);
            if (users.isEmpty()) {
                roomParticipants.remove(problemId);
            }
        }
        Set<Long> rooms = sessionRooms.get(sessionId);
        if (rooms != null) {
            rooms.remove(problemId);
        }
        return getOnlineUsers(problemId);
    }

    public List<UserSummaryDto> getOnlineUsers(Long problemId) {
        Map<String, UserSummaryDto> users = roomParticipants.get(problemId);
        if (users == null || users.isEmpty()) {
            return List.of();
        }
        Map<Long, UserSummaryDto> dedupedByUserId = new LinkedHashMap<>();
        for (UserSummaryDto u : users.values()) {
            dedupedByUserId.putIfAbsent(u.id(), u);
        }
        return new ArrayList<>(dedupedByUserId.values());
    }

    @EventListener
    public void onSessionDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();
        if (sessionId == null) return;

        Set<Long> rooms = sessionRooms.remove(sessionId);
        if (rooms == null) return;

        String username = accessor.getUser() != null ? accessor.getUser().getName() : null;
        for (Long problemId : rooms) {
            List<UserSummaryDto> online = leaveRoom(problemId, sessionId);
            messagingTemplate.convertAndSend(
                    "/topic/problems/" + problemId + "/presence",
                    new PresenceEventDto(problemId, online, "LEAVE", username)
            );
            if (username != null) {
                messagingTemplate.convertAndSend(
                        "/topic/problems/" + problemId,
                        new ChatMessageDto(
                                null,
                                problemId,
                                null,
                                username,
                                null,
                                username + " left the discussion",
                                MessageType.LEAVE,
                                Instant.now()
                        )
                );
            }
        }
    }
}
