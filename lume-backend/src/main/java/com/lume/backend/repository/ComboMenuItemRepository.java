package com.lume.backend.repository;

import com.lume.backend.entity.ComboMenuItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ComboMenuItemRepository extends JpaRepository<ComboMenuItem, Long> {
    List<ComboMenuItem> findByComboMenuIdOrderByIdAsc(Long comboMenuId);
    void deleteByComboMenuId(Long comboMenuId);
}
