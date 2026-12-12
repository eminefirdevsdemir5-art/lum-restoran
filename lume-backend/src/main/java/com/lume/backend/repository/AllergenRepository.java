package com.lume.backend.repository;

import com.lume.backend.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AllergenRepository extends JpaRepository<Allergen, Long> {
    Optional<Allergen> findByCode(String code);
    List<Allergen> findByCodeIn(List<String> codes);
}
