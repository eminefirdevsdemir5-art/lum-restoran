package com.lume.backend.repository;

import com.lume.backend.entity.RestaurantReview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface RestaurantReviewRepository extends JpaRepository<RestaurantReview, Long> {
    List<RestaurantReview> findAllByOrderByCreatedAtDesc();
    List<RestaurantReview> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<RestaurantReview> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
}
