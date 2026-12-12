package com.lume.backend.repository;

import com.lume.backend.entity.ComboMenu;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ComboMenuRepository extends JpaRepository<ComboMenu, Long> {
    Optional<ComboMenu> findByCode(String code);
    List<ComboMenu> findAllByOrderByIdAsc();
}
