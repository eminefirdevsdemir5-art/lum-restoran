package com.lume.backend.repository;

import com.lume.backend.entity.WaiterCall;
import com.lume.common.enums.DomainEnums.WaiterCallStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface WaiterCallRepository extends JpaRepository<WaiterCall, Long> {
    List<WaiterCall> findByStatusInOrderByCreatedAtDesc(List<WaiterCallStatus> statuses);
    List<WaiterCall> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
}
