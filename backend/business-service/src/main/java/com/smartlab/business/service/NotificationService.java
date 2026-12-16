package com.smartlab.business.service;

import com.smartlab.business.dto.NotificationAuditDtos.NotificationDto;
import com.smartlab.business.dto.PagedResponse;
import com.smartlab.business.entity.Notification;
import com.smartlab.business.entity.enums.NotificationType;
import com.smartlab.business.exception.ResourceNotFoundException;
import com.smartlab.business.repository.NotificationRepository;
import com.smartlab.business.security.UserPrincipal;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void notifyUser(Long userId, String title, String message, NotificationType type, Long referenceId) {
        if (userId == null) {
            return;
        }
        Notification n = new Notification();
        n.setUserId(userId);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type);
        n.setReferenceId(referenceId);
        n.setRead(false);
        notificationRepository.save(n);
    }

    @Transactional(readOnly = true)
    public PagedResponse<NotificationDto> getForUser(Long userId, Pageable pageable) {
        return PagedResponse.from(
                notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable),
                n -> new NotificationDto(
                        n.getId(), n.getUserId(), n.getTitle(), n.getMessage(),
                        n.getType(), n.getReferenceId(), n.isRead(), n.getCreatedAt()
                )
        );
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markRead(Long notificationId, UserPrincipal user) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + notificationId));
        if (!n.getUserId().equals(user.userId())) {
            throw new AccessDeniedException("Cannot modify another user's notification");
        }
        n.setRead(true);
        notificationRepository.save(n);
    }

    @Transactional
    public int markAllRead(Long userId) {
        return notificationRepository.markAllReadByUserId(userId);
    }
}
