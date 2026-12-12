package com.lume.backend.repository;

import com.lume.backend.entity.Order;
import com.lume.common.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByOrderNumber(String orderNumber);
    List<Order> findByCustomerIdOrderByOrderedAtDesc(Long customerId);
    List<Order> findByTableIdAndStatusNotInOrderByOrderedAtDesc(Long tableId, List<OrderStatus> excluded);
    List<Order> findByTableSessionIdOrderByOrderedAtDesc(Long tableSessionId);
    List<Order> findByStatusInOrderByOrderedAtAsc(List<OrderStatus> statuses);
    List<Order> findByOrderedAtBetweenOrderByOrderedAtDesc(LocalDateTime start, LocalDateTime end);
    long countByStatusIn(List<OrderStatus> statuses);
    List<Order> findByWaiterIdOrderByOrderedAtDesc(Long waiterId);
}
