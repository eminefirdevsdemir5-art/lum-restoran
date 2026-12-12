package com.lume.backend.repository;

import com.lume.backend.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReviewImageRepository extends JpaRepository<ReviewImage, Long> {
    List<ReviewImage> findByProductReviewId(Long productReviewId);
}
