package com.lume.backend.repository;

import com.lume.backend.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop100ByRecipientUserIdOrTargetRoleOrderByCreatedAtDesc(Long recipientUserId, String targetRole);
    List<Notification> findTop100ByOrderByCreatedAtDesc();
}
