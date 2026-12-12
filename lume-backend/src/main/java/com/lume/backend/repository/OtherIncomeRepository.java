package com.lume.backend.repository;

import com.lume.backend.entity.OtherIncome;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface OtherIncomeRepository extends JpaRepository<OtherIncome, Long> {
    Optional<OtherIncome> findByDedupKey(String dedupKey);
    List<OtherIncome> findByIncomeDateBetweenOrderByIncomeDateDesc(LocalDate start, LocalDate end);
    List<OtherIncome> findAllByOrderByIncomeDateDesc();
}
