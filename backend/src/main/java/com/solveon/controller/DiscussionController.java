package com.solveon.controller;

import com.solveon.dto.ApiResponse;
import com.solveon.dto.discussion.ChatMessageDto;
import com.solveon.dto.discussion.ChatMessageDto.SendChatRequest;
import com.solveon.dto.discussion.TypingEventDto;
import com.solveon.dto.user.UserSummaryDto;
import com.solveon.security.UserPrincipal;
import com.solveon.service.DiscussionService;
import com.solveon.websocket.RoomPresenceTracker;
import jakarta.validation.Valid;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
public class DiscussionController {

    private final DiscussionService discussionService;
    private final RoomPresenceTracker presenceTracker;
    private final SimpMessagingTemplate messagingTemplate;

    public DiscussionController(
            DiscussionService discussionService,
            RoomPresenceTracker presenceTracker,
            SimpMessagingTemplate messagingTemplate) {
        this.discussionService = discussionService;
        this.presenceTracker = presenceTracker;
        this.messagingTemplate = messagingTemplate;
    }

    @GetMapping("/api/problems/{problemId}/messages")
    public ApiResponse<List<ChatMessageDto>> getMessageHistory(@PathVariable Long problemId) {
        return ApiResponse.ok(discussionService.getHistory(problemId));
    }

    @GetMapping("/api/problems/{problemId}/presence")
    public ApiResponse<List<UserSummaryDto>> getOnlineParticipants(@PathVariable Long problemId) {
        return ApiResponse.ok(presenceTracker.getOnlineUsers(problemId));
    }

    @PostMapping("/api/problems/{problemId}/messages")
    public ApiResponse<ChatMessageDto> postMessageRest(
            @PathVariable Long problemId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody SendChatRequest request) {
        return ApiResponse.ok(discussionService.postChatMessage(problemId, principal.getId(), request.content()));
    }

    @MessageMapping("/problems/{problemId}/chat")
    public void sendChat(
            @DestinationVariable Long problemId,
            @Payload SendChatRequest payload,
            Principal principal) {
        UserPrincipal user = extractUserPrincipal(principal);
        if (user == null || payload == null || payload.content() == null) return;
        discussionService.postChatMessage(problemId, user.getId(), payload.content());
    }

    @MessageMapping("/problems/{problemId}/join")
    public void joinRoom(
            @DestinationVariable Long problemId,
            SimpMessageHeaderAccessor headerAccessor,
            Principal principal) {
        UserPrincipal user = extractUserPrincipal(principal);
        if (user == null) return;
        discussionService.handleJoin(problemId, headerAccessor.getSessionId(), user.getId());
    }

    @MessageMapping("/problems/{problemId}/leave")
    public void leaveRoom(
            @DestinationVariable Long problemId,
            SimpMessageHeaderAccessor headerAccessor,
            Principal principal) {
        UserPrincipal user = extractUserPrincipal(principal);
        if (user == null) return;
        discussionService.handleLeave(problemId, headerAccessor.getSessionId(), user.getId(), user.getUsername());
    }

    @MessageMapping("/problems/{problemId}/typing")
    public void typing(
            @DestinationVariable Long problemId,
            @Payload Map<String, Boolean> body,
            Principal principal) {
        UserPrincipal user = extractUserPrincipal(principal);
        if (user == null) return;
        boolean isTyping = Boolean.TRUE.equals(body != null ? body.get("typing") : false);
        messagingTemplate.convertAndSend(
                "/topic/problems/" + problemId + "/typing",
                new TypingEventDto(problemId, user.getUsername(), isTyping)
        );
    }

    private UserPrincipal extractUserPrincipal(Principal principal) {
        if (principal instanceof Authentication auth && auth.getPrincipal() instanceof UserPrincipal up) {
            return up;
        }
        return null;
    }
}
