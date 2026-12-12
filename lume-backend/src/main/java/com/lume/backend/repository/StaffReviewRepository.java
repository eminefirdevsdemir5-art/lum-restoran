package com.lume.backend.repository;

import com.lume.backend.entity.StaffReview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StaffReviewRepository extends JpaRepository<StaffReview, Long> {
    List<StaffReview> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId);
    List<StaffReview> findAllByOrderByCreatedAtDesc();
}
