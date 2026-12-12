package com.lume.backend.repository;

import com.lume.backend.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MembershipLevelRepository extends JpaRepository<MembershipLevel, Long> {
    List<MembershipLevel> findAllByOrderByMinLifetimePointsAsc();
    Optional<MembershipLevel> findByCode(String code);
}
