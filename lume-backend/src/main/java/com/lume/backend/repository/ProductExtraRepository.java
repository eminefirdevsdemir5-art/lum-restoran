package com.lume.backend.repository;

import com.lume.backend.entity.ProductExtra;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductExtraRepository extends JpaRepository<ProductExtra, Long> {
    List<ProductExtra> findByProductIdOrderByIdAsc(Long productId);
    List<ProductExtra> findByIdIn(List<Long> ids);
}
