package com.example.newsrec.notification;

import com.example.newsrec.common.ApiException;
import com.example.newsrec.common.PageResponse;
import com.example.newsrec.user.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public void notify(User actor, String recipientId, String type, String targetType, String targetId, String message) {
        if (recipientId == null || actor == null || recipientId.equals(actor.getId())) {
            return;
        }
        Notification n = new Notification();
        n.setRecipientId(recipientId);
        n.setActorId(actor.getId());
        n.setActorUsername(actor.getUsername());
        n.setActorName(actor.getName());
        n.setActorAvatarUrl(actor.getProfileImageUrl());
        n.setType(type);
        n.setTargetType(targetType);
        n.setTargetId(targetId);
        n.setMessage(message);
        n.setCreatedAt(Instant.now());
        notificationRepository.save(n);
    }

    public PageResponse<Notification> list(String userId, int page, int size) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(50, Math.max(1, size));
        Page<Notification> result = notificationRepository.findByRecipientIdOrderByCreatedAtDesc(
                userId, PageRequest.of(safePage - 1, safeSize)
        );
        return PageResponse.of(result.getContent(), safePage, safeSize, result.getTotalElements());
    }

    public long unreadCount(String userId) {
        return notificationRepository.countByRecipientIdAndReadFalse(userId);
    }

    public Notification markRead(String notificationId, String userId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found"));
        if (!userId.equals(n.getRecipientId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot access another user's notification");
        }
        n.setRead(true);
        return notificationRepository.save(n);
    }

    public void markAllRead(String userId) {
        List<Notification> unread = notificationRepository.findByRecipientIdAndReadFalse(userId);
        if (unread.isEmpty()) return;
        for (Notification n : unread) {
            n.setRead(true);
        }
        notificationRepository.saveAll(unread);
    }
}

