package com.lume.backend.repository;

import com.lume.backend.entity.RestaurantTable;
import com.lume.common.enums.TableStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RestaurantTableRepository extends JpaRepository<RestaurantTable, Long> {
    List<RestaurantTable> findByActiveTrueOrderBySectionIdAscTableNumberAsc();
    List<RestaurantTable> findBySectionIdAndActiveTrueOrderByTableNumberAsc(Long sectionId);
    Optional<RestaurantTable> findByTableCode(String tableCode);
    Optional<RestaurantTable> findByQrCodeKey(String qrCodeKey);
    long countByActiveTrueAndStatus(TableStatus status);
    List<RestaurantTable> findByAssignedWaiterIdAndActiveTrue(Long waiterId);
}
