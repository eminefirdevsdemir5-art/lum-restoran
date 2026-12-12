package com.lume.backend.repository;

import com.lume.backend.entity.RestaurantSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RestaurantSettingRepository extends JpaRepository<RestaurantSetting, Long> {
    Optional<RestaurantSetting> findBySettingKey(String settingKey);
}
