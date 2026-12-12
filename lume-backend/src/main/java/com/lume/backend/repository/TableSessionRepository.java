package com.lume.backend.repository;

import com.lume.backend.entity.TableSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TableSessionRepository extends JpaRepository<TableSession, Long> {
    Optional<TableSession> findFirstByTableIdAndStatusOrderByOpenedAtDesc(Long tableId, String status);
    Optional<TableSession> findBySessionToken(String sessionToken);
    List<TableSession> findByStatusAndOpenedAtBetween(String status, LocalDateTime start, LocalDateTime end);
    List<TableSession> findByOpenedAtBetween(LocalDateTime start, LocalDateTime end);
}
