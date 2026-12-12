package com.lume.backend.repository;

import com.lume.backend.entity.Shift;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface ShiftRepository extends JpaRepository<Shift, Long> {
    List<Shift> findByShiftDateBetweenOrderByShiftDateAscStartTimeAsc(LocalDate start, LocalDate end);
    List<Shift> findByEmployeeIdOrderByShiftDateDesc(Long employeeId);
}
