package com.lume.backend.repository;

import com.lume.backend.entity.PointTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PointTransactionRepository extends JpaRepository<PointTransaction, Long> {
    List<PointTransaction> findTop50ByLoyaltyAccountIdOrderByCreatedAtDesc(Long loyaltyAccountId);
    boolean existsByOrderIdAndTransactionType(Long orderId, String transactionType);
}
