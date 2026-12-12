package com.lume.backend.repository;

import com.lume.backend.entity.OrderItemExtra;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OrderItemExtraRepository extends JpaRepository<OrderItemExtra, Long> {
    List<OrderItemExtra> findByOrderItemId(Long orderItemId);
    List<OrderItemExtra> findByOrderItemIdIn(List<Long> orderItemIds);
}
