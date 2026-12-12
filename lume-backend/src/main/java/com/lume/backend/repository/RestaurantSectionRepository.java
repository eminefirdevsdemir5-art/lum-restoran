package com.lume.backend.repository;

import com.lume.backend.entity.RestaurantSection;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RestaurantSectionRepository extends JpaRepository<RestaurantSection, Long> {
    List<RestaurantSection> findByActiveTrueOrderByDisplayOrderAsc();
    Optional<RestaurantSection> findByCode(String code);
}
