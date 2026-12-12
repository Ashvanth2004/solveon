package com.solveon.service;

import com.solveon.dto.PagedResponse;
import com.solveon.dto.notification.NotificationDto;
import com.solveon.entity.Notification;
import com.solveon.entity.NotificationType;
import com.solveon.entity.User;
import com.solveon.exception.ForbiddenException;
import com.solveon.exception.ResourceNotFoundException;
import com.solveon.mapper.DtoMapper;
import com.solveon.repository.NotificationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(
            NotificationRepository notificationRepository,
            SimpMessagingTemplate messagingTemplate) {
        this.notificationRepository = notificationRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional
    public void sendNotification(
            User recipient,
            User actor,
            NotificationType type,
            String title,
            String message,
            String linkUrl,
            Long referenceId) {

        if (recipient == null || (actor != null && recipient.getId().equals(actor.getId()))) {
            return;
        }
        if (!isEnabledForUser(recipient, type)) {
            return;
        }

        Notification notification = new Notification();
        notification.setRecipient(recipient);
        notification.setActor(actor);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setLinkUrl(linkUrl);
        notification.setReferenceId(referenceId);
        notification.setIsRead(false);

        Notification saved = notificationRepository.save(notification);
        NotificationDto dto = DtoMapper.toNotificationDto(saved);

        messagingTemplate.convertAndSendToUser(
                recipient.getUsername(),
                "/queue/notifications",
                dto
        );
    }

    @Transactional(readOnly = true)
    public PagedResponse<NotificationDto> getNotifications(Long userId, int page, int size) {
        Page<Notification> result = notificationRepository.findByRecipientIdOrderByCreatedAtDesc(
                userId, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        List<NotificationDto> dtos = result.getContent().stream()
                .map(DtoMapper::toNotificationDto)
                .toList();
        return PagedResponse.from(result, dtos);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByRecipientIdAndIsReadFalse(userId);
    }

    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getRecipient().getId().equals(userId)) {
            throw new ForbiddenException("Cannot modify another user's notification");
        }
        notification.setIsRead(true);
        notificationRepository.save(notification);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        notificationRepository.markAllReadByRecipientId(userId);
    }

    private boolean isEnabledForUser(User user, NotificationType type) {
        return switch (type) {
            case NEW_SOLUTION, ACCEPTED_SOLUTION, AI_DRAFT_READY -> Boolean.TRUE.equals(user.getNotifySolutions());
            case NEW_COMMENT -> Boolean.TRUE.equals(user.getNotifyComments());
            case NEW_MESSAGE, AI_MENTION -> Boolean.TRUE.equals(user.getNotifyMessages());
            case UPVOTE -> Boolean.TRUE.equals(user.getNotifyUpvotes());
            case SYSTEM -> true;
        };
    }
}
