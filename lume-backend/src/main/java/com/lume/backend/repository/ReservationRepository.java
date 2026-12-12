package com.lume.backend.repository;

import com.lume.backend.entity.Reservation;
import com.lume.common.enums.DomainEnums.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    List<Reservation> findByCustomerIdOrderByReservationDateDescStartTimeDesc(Long customerId);
    List<Reservation> findByReservationDateOrderByStartTimeAsc(LocalDate date);
    List<Reservation> findByReservationDateBetweenOrderByReservationDateDescStartTimeAsc(LocalDate start, LocalDate end);
    List<Reservation> findByTableIdAndReservationDateAndStatusIn(Long tableId, LocalDate date, List<ReservationStatus> statuses);
    long countByStatus(ReservationStatus status);
}
