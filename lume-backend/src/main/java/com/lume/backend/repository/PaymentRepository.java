package com.lume.backend.repository;

import com.lume.backend.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByIdempotencyKey(String idempotencyKey);
    List<Payment> findByOrderIdOrderByPaidAtDesc(Long orderId);
    List<Payment> findByStatusAndPaidAtBetweenOrderByPaidAtDesc(String status, LocalDateTime start, LocalDateTime end);
    List<Payment> findAllByOrderByPaidAtDesc();
}
