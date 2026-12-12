package com.lume.backend.repository;

import com.lume.backend.entity.StockTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StockTransactionRepository extends JpaRepository<StockTransaction, Long> {
    List<StockTransaction> findTop200ByOrderByCreatedAtDesc();
    List<StockTransaction> findByIngredientIdOrderByCreatedAtDesc(Long ingredientId);
}
