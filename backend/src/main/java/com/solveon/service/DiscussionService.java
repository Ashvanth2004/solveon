package com.solveon.service;

import com.solveon.ai.AiCopilotService;
import com.solveon.dto.discussion.ChatMessageDto;
import com.solveon.dto.discussion.PresenceEventDto;
import com.solveon.dto.user.UserSummaryDto;
import com.solveon.entity.*;
import com.solveon.exception.BadRequestException;
import com.solveon.exception.ResourceNotFoundException;
import com.solveon.mapper.DtoMapper;
import com.solveon.repository.MessageRepository;
import com.solveon.repository.ProblemRepository;
import com.solveon.repository.UserRepository;
import com.solveon.websocket.RoomPresenceTracker;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class DiscussionService {

    private final MessageRepository messageRepository;
    private final ProblemRepository problemRepository;
    private final UserRepository userRepository;
    private final RoomPresenceTracker presenceTracker;
    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;
    private final AiCopilotService aiCopilotService;

    public DiscussionService(
            MessageRepository messageRepository,
            ProblemRepository problemRepository,
            UserRepository userRepository,
            RoomPresenceTracker presenceTracker,
            NotificationService notificationService,
            SimpMessagingTemplate messagingTemplate,
            AiCopilotService aiCopilotService) {
        this.messageRepository = messageRepository;
        this.problemRepository = problemRepository;
        this.userRepository = userRepository;
        this.presenceTracker = presenceTracker;
        this.notificationService = notificationService;
        this.messagingTemplate = messagingTemplate;
        this.aiCopilotService = aiCopilotService;
    }

    @Transactional(readOnly = true)
    public List<ChatMessageDto> getHistory(Long problemId) {
        if (!problemRepository.existsById(problemId)) {
            throw new ResourceNotFoundException("Problem not found");
        }
        return messageRepository.findTop100ByProblemIdOrderByCreatedAtAsc(problemId).stream()
                .map(DtoMapper::toChatMessageDto)
                .toList();
    }

    @Transactional
    public ChatMessageDto postChatMessage(Long problemId, Long senderId, String content) {
        if (content == null || content.isBlank()) {
            throw new BadRequestException("Message content cannot be empty");
        }
        Problem problem = problemRepository.findWithDetailsById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Problem not found"));
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Message message = new Message();
        message.setProblem(problem);
        message.setSender(sender);
        message.setContent(content.trim());
        message.setMessageType(MessageType.CHAT);

        Message saved = messageRepository.save(message);
        ChatMessageDto dto = DtoMapper.toChatMessageDto(saved);

        messagingTemplate.convertAndSend("/topic/problems/" + problemId, dto);

        notificationService.sendNotification(
                problem.getAuthor(),
                sender,
                NotificationType.NEW_MESSAGE,
                "New message in discussion room",
                sender.getUsername() + " sent a message in \"" + problem.getTitle() + "\"",
                "/problems/" + problemId + "/discuss",
                saved.getId()
        );

        if (content.toLowerCase().contains("@solveon")) {
            aiCopilotService.respondInRoom(problemId, content);
        }

        return dto;
    }

    @Transactional(readOnly = true)
    public void handleJoin(Long problemId, String sessionId, Long userId) {
        if (!problemRepository.existsById(problemId)) {
            throw new ResourceNotFoundException("Problem not found");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        UserSummaryDto summary = DtoMapper.toUserSummary(user);

        List<UserSummaryDto> online = presenceTracker.joinRoom(problemId, sessionId, summary);

        messagingTemplate.convertAndSend(
                "/topic/problems/" + problemId + "/presence",
                new PresenceEventDto(problemId, online, "JOIN", user.getUsername())
        );

        messagingTemplate.convertAndSend(
                "/topic/problems/" + problemId,
                new ChatMessageDto(
                        null,
                        problemId,
                        user.getId(),
                        user.getUsername(),
                        user.getAvatarUrl(),
                        user.getUsername() + " joined the discussion",
                        MessageType.JOIN,
                        Instant.now()
                )
        );
    }

    public void handleLeave(Long problemId, String sessionId, Long userId, String username) {
        List<UserSummaryDto> online = presenceTracker.leaveRoom(problemId, sessionId);
        messagingTemplate.convertAndSend(
                "/topic/problems/" + problemId + "/presence",
                new PresenceEventDto(problemId, online, "LEAVE", username)
        );
        messagingTemplate.convertAndSend(
                "/topic/problems/" + problemId,
                new ChatMessageDto(
                        null,
                        problemId,
                        userId,
                        username,
                        null,
                        username + " left the discussion",
                        MessageType.LEAVE,
                        Instant.now()
                )
        );
    }
}
