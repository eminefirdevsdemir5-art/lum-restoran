package com.lume.backend.service;

import com.lume.backend.entity.AuditLog;
import com.lume.backend.entity.Notification;
import com.lume.backend.entity.User;
import com.lume.backend.repository.AuditLogRepository;
import com.lume.backend.repository.NotificationRepository;
import com.lume.backend.security.LumeUserDetails;
import com.lume.backend.security.SecurityUtils;
import com.lume.backend.websocket.RealtimeWebSocketHandler;
import com.lume.common.dto.OperationsDtos.NotificationDto;
import com.lume.common.dto.OperationsDtos.RealtimeEventDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuditAndNotificationService {

    private final AuditLogRepository auditLogRepository;
    private final NotificationRepository notificationRepository;
    private final RealtimeWebSocketHandler webSocketHandler;

    public AuditAndNotificationService(
            AuditLogRepository auditLogRepository,
            NotificationRepository notificationRepository,
            RealtimeWebSocketHandler webSocketHandler
    ) {
        this.auditLogRepository = auditLogRepository;
        this.notificationRepository = notificationRepository;
        this.webSocketHandler = webSocketHandler;
    }

    @Transactional
    public void audit(String actionType, String entityType, String entityId, String details) {
        AuditLog log = new AuditLog();
        LumeUserDetails user = SecurityUtils.currentUserOrNull();
        if (user != null) {
            log.setUserId(user.getUserId());
            log.setUsername(user.getUsername());
            log.setRoleName(user.getPrimaryRole().name());
        } else {
            log.setUsername("SYSTEM");
            log.setRoleName("SYSTEM");
        }
        log.setActionType(actionType);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details);
        auditLogRepository.save(log);
    }

    @Transactional
    public void notifyRole(String targetRole, String category, String title, String message, String refType, Long refId) {
        Notification n = new Notification();
        n.setTargetRole(targetRole);
        n.setCategory(category);
        n.setTitle(title);
        n.setMessage(message);
        n.setReferenceType(refType);
        n.setReferenceId(refId);
        notificationRepository.save(n);

        webSocketHandler.broadcast(new RealtimeEventDto(
                category, targetRole, null, title, message, refId, LocalDateTime.now()
        ));
    }

    @Transactional
    public void notifyUser(User user, String category, String title, String message, String refType, Long refId) {
        if (user == null) return;
        Notification n = new Notification();
        n.setRecipientUser(user);
        n.setCategory(category);
        n.setTitle(title);
        n.setMessage(message);
        n.setReferenceType(refType);
        n.setReferenceId(refId);
        notificationRepository.save(n);

        webSocketHandler.broadcast(new RealtimeEventDto(
                category, null, user.getId(), title, message, refId, LocalDateTime.now()
        ));
    }

    public void broadcastRefresh(String eventType, String targetRole, Long targetUserId, String title, String message, Long refId) {
        webSocketHandler.broadcast(new RealtimeEventDto(
                eventType, targetRole, targetUserId, title, message, refId, LocalDateTime.now()
        ));
    }

    public List<NotificationDto> getMyNotifications(Long userId, String role) {
        List<Notification> list = "ADMIN".equalsIgnoreCase(role)
                ? notificationRepository.findTop100ByOrderByCreatedAtDesc()
                : notificationRepository.findTop100ByRecipientUserIdOrTargetRoleOrderByCreatedAtDesc(userId, role);
        return list.stream().map(this::toDto).toList();
    }

    @Transactional
    public void markAsRead(Long id, Long userId, String role) {
        notificationRepository.findById(id).ifPresent(n -> {
            boolean allowed = "ADMIN".equalsIgnoreCase(role)
                    || (n.getRecipientUser() != null && n.getRecipientUser().getId().equals(userId))
                    || (n.getTargetRole() != null && n.getTargetRole().equalsIgnoreCase(role));
            if (allowed) {
                n.setRead(true);
                notificationRepository.save(n);
            }
        });
    }

    @Transactional
    public void markAllAsRead(Long userId, String role) {
        List<Notification> list = "ADMIN".equalsIgnoreCase(role)
                ? notificationRepository.findTop100ByOrderByCreatedAtDesc()
                : notificationRepository.findTop100ByRecipientUserIdOrTargetRoleOrderByCreatedAtDesc(userId, role);
        for (Notification n : list) {
            if (!n.isRead()) {
                n.setRead(true);
            }
        }
        notificationRepository.saveAll(list);
    }

    private NotificationDto toDto(Notification n) {
        return new NotificationDto(
                n.getId(), n.getTargetRole(), n.getCategory(), n.getTitle(), n.getMessage(),
                n.getReferenceType(), n.getReferenceId(), n.isRead(), n.getCreatedAt()
        );
    }
}
