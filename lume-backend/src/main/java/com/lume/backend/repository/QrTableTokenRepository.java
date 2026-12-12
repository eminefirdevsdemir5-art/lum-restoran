package com.lume.backend.repository;

import com.lume.backend.entity.QrTableToken;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface QrTableTokenRepository extends JpaRepository<QrTableToken, Long> {
    Optional<QrTableToken> findByAccessTokenAndActiveTrue(String accessToken);
    Optional<QrTableToken> findFirstByTableIdAndActiveTrueOrderByCreatedAtDesc(Long tableId);
}
