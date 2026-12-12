package com.lume.backend.repository;

import com.lume.backend.entity.RewardRedemption;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RewardRedemptionRepository extends JpaRepository<RewardRedemption, Long> {
    List<RewardRedemption> findByCustomerIdOrderByRedeemedAtDesc(Long customerId);
    List<RewardRedemption> findAllByOrderByRedeemedAtDesc();
}
