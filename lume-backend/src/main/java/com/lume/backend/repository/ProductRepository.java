package com.lume.backend.repository;

import com.lume.backend.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByComboComponentOnlyFalseOrderByCategoryIdAscIdAsc();
    List<Product> findByCategoryIdAndComboComponentOnlyFalseOrderByIdAsc(Long categoryId);
    Optional<Product> findBySku(String sku);
    Optional<Product> findByNameIgnoreCase(String name);
    long countByCategoryIdAndComboComponentOnlyFalse(Long categoryId);
}
