package com.lume.backend.repository;

import com.lume.backend.entity.ProductReview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProductReviewRepository extends JpaRepository<ProductReview, Long> {
    List<ProductReview> findByProductIdOrderByCreatedAtDesc(Long productId);
    List<ProductReview> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    Optional<ProductReview> findByOrderItemId(Long orderItemId);
    boolean existsByOrderItemId(Long orderItemId);
}
