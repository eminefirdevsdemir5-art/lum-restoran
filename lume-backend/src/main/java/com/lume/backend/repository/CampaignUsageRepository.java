package com.lume.backend.repository;

import com.lume.backend.entity.CampaignUsage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CampaignUsageRepository extends JpaRepository<CampaignUsage, Long> {
    List<CampaignUsage> findByCampaignId(Long campaignId);
}
