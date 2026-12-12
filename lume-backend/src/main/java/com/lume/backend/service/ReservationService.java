package com.lume.backend.service;

import com.lume.backend.entity.*;
import com.lume.backend.exception.LumeBusinessException;
import com.lume.backend.repository.*;
import com.lume.common.dto.OperationsDtos.*;
import com.lume.common.dto.TableDtos.TableDto;
import com.lume.common.enums.DomainEnums.ReservationStatus;
import com.lume.common.enums.RoleName;
import com.lume.common.enums.TableStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Service
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final RestaurantTableRepository tableRepository;
    private final RestaurantSectionRepository sectionRepository;
    private final CustomerRepository customerRepository;
    private final RestaurantSettingRepository settingRepository;
    private final TableAndQrService tableAndQrService;
    private final AuditAndNotificationService notificationService;

    public ReservationService(
            ReservationRepository reservationRepository,
            RestaurantTableRepository tableRepository,
            RestaurantSectionRepository sectionRepository,
            CustomerRepository customerRepository,
            RestaurantSettingRepository settingRepository,
            TableAndQrService tableAndQrService,
            AuditAndNotificationService notificationService
    ) {
        this.reservationRepository = reservationRepository;
        this.tableRepository = tableRepository;
        this.sectionRepository = sectionRepository;
        this.customerRepository = customerRepository;
        this.settingRepository = settingRepository;
        this.tableAndQrService = tableAndQrService;
        this.notificationService = notificationService;
    }

    public List<TableDto> findAvailableTables(LocalDate date, LocalTime startTime, int guestCount, Long sectionId) {
        int durationMinutes = getDurationMinutes();
        LocalTime endTime = startTime.plusMinutes(durationMinutes);
        List<RestaurantTable> candidates = sectionId != null
                ? tableRepository.findBySectionIdAndActiveTrueOrderByTableNumberAsc(sectionId)
                : tableRepository.findByActiveTrueOrderBySectionIdAscTableNumberAsc();
        return candidates.stream()
                .filter(t -> t.getCapacity() >= guestCount)
                .filter(t -> !hasConflict(t.getId(), date, startTime, endTime, null))
                .map(tableAndQrService::toTableDto)
                .toList();
    }

    @Transactional
    public ReservationDto createReservation(ReservationCreateRequest req, Long customerId) {
        if (req.reservationDate() == null || req.startTime() == null) {
            throw new LumeBusinessException("Tarih ve saat seçimi zorunludur.");
        }
        LocalDateTime startDt = LocalDateTime.of(req.reservationDate(), req.startTime());
        if (startDt.isBefore(LocalDateTime.now())) {
            throw new LumeBusinessException("Geçmiş bir tarih veya saate rezervasyon yapılamaz.");
        }

        LocalTime openTime = LocalTime.parse(getSetting("reservation.open_time", "09:00"));
        LocalTime closeTime = LocalTime.parse(getSetting("reservation.close_time", "23:00"));
        if (req.startTime().isBefore(openTime) || req.startTime().isAfter(closeTime)) {
            throw new LumeBusinessException("Rezervasyon saatleri " + openTime + " ile " + closeTime + " arasındadır.");
        }

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new LumeBusinessException("Müşteri profili bulunamadı."));
        RestaurantTable table = tableRepository.findById(req.tableId())
                .orElseThrow(() -> new LumeBusinessException("Seçilen masa bulunamadı."));
        if (req.guestCount() < 1 || req.guestCount() > table.getCapacity()) {
            throw new LumeBusinessException("Kişi sayısı (" + req.guestCount() + "), seçilen "
                    + table.getTableCode() + " masasının kapasitesini (" + table.getCapacity() + ") aşıyor.");
        }

        int duration = getDurationMinutes();
        LocalTime endTime = req.startTime().plusMinutes(duration);
        if (hasConflict(table.getId(), req.reservationDate(), req.startTime(), endTime, null)) {
            throw new LumeBusinessException(table.getTableCode() + " masası seçilen tarih ve saat aralığında doludur.");
        }

        Reservation res = new Reservation();
        res.setReservationCode("RZV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        res.setCustomer(customer);
        res.setSection(table.getSection());
        res.setTable(table);
        res.setReservationDate(req.reservationDate());
        res.setStartTime(req.startTime());
        res.setEndTime(endTime);
        res.setGuestCount(req.guestCount());
        res.setStatus(ReservationStatus.PENDING);
        res.setOccasion(req.occasion());
        res.setSpecialRequests(req.specialRequests());
        res = reservationRepository.save(res);

        notificationService.notifyRole("ADMIN", "RESERVATION_CREATED",
                "Yeni Rezervasyon Talebi: " + res.getReservationCode(),
                customer.getUser().getFullName() + " – " + table.getTableCode() + " (" + req.reservationDate() + " " + req.startTime() + ")",
                "RESERVATION", res.getId());
        return toDto(res);
    }

    @Transactional
    public ReservationDto updateStatus(Long id, ReservationStatus newStatus, String adminNote, Long actingUserId, RoleName role) {
        Reservation res = reservationRepository.findById(id)
                .orElseThrow(() -> new LumeBusinessException("Rezervasyon bulunamadı."));
        if (role == RoleName.CUSTOMER) {
            if (!res.getCustomer().getUser().getId().equals(actingUserId)) {
                throw new LumeBusinessException("Başka bir müşterinin rezervasyonunu değiştiremezsiniz.", HttpStatus.FORBIDDEN);
            }
            if (newStatus != ReservationStatus.CANCELLED) {
                throw new LumeBusinessException("Müşteri yalnızca kendi rezervasyonunu iptal edebilir.", HttpStatus.FORBIDDEN);
            }
        }
        res.setStatus(newStatus);
        if (adminNote != null) res.setAdminNote(adminNote);
        res = reservationRepository.save(res);

        if (newStatus == ReservationStatus.CONFIRMED && res.getReservationDate().equals(LocalDate.now())
                && res.getTable().getStatus() == TableStatus.AVAILABLE) {
            res.getTable().setStatus(TableStatus.RESERVED);
            tableRepository.save(res.getTable());
        }

        if (newStatus == ReservationStatus.CONFIRMED) {
            notificationService.notifyUser(res.getCustomer().getUser(), "RESERVATION_CONFIRMED",
                    "Rezervasyonunuz Onaylandı!",
                    res.getReservationCode() + " – " + res.getTable().getTableCode() + " (" + res.getReservationDate() + " " + res.getStartTime() + ")",
                    "RESERVATION", res.getId());
        } else if (newStatus == ReservationStatus.CANCELLED) {
            notificationService.notifyUser(res.getCustomer().getUser(), "RESERVATION_CANCELLED",
                    "Rezervasyon İptal Edildi",
                    res.getReservationCode() + " numaralı rezervasyon iptal edildi.",
                    "RESERVATION", res.getId());
        }
        return toDto(res);
    }

    public List<ReservationDto> listCustomerReservations(Long customerId) {
        return reservationRepository.findByCustomerIdOrderByReservationDateDescStartTimeDesc(customerId)
                .stream().map(this::toDto).toList();
    }

    public List<ReservationDto> listAllReservations(LocalDate from, LocalDate to) {
        LocalDate start = from != null ? from : LocalDate.now().minusMonths(1);
        LocalDate end = to != null ? to : LocalDate.now().plusMonths(3);
        return reservationRepository.findByReservationDateBetweenOrderByReservationDateDescStartTimeAsc(start, end)
                .stream().map(this::toDto).toList();
    }

    private boolean hasConflict(Long tableId, LocalDate date, LocalTime start, LocalTime end, Long ignoreId) {
        List<Reservation> existing = reservationRepository.findByTableIdAndReservationDateAndStatusIn(
                tableId, date, List.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED));
        for (Reservation r : existing) {
            if (ignoreId != null && ignoreId.equals(r.getId())) continue;
            if (start.isBefore(r.getEndTime()) && end.isAfter(r.getStartTime())) {
                return true;
            }
        }
        return false;
    }

    private int getDurationMinutes() {
        try {
            return Integer.parseInt(getSetting("reservation.duration_minutes", "120"));
        } catch (Exception e) {
            return 120;
        }
    }

    private String getSetting(String key, String fallback) {
        return settingRepository.findBySettingKey(key).map(RestaurantSetting::getSettingValue).orElse(fallback);
    }

    private ReservationDto toDto(Reservation r) {
        return new ReservationDto(
                r.getId(), r.getReservationCode(), r.getCustomer().getId(),
                r.getCustomer().getUser().getFullName(), r.getCustomer().getUser().getPhone(),
                r.getSection().getId(), r.getSection().getName(),
                r.getTable().getId(), r.getTable().getTableCode(), r.getTable().getCapacity(),
                r.getReservationDate(), r.getStartTime(), r.getEndTime(), r.getGuestCount(),
                r.getStatus(), r.getOccasion(), r.getSpecialRequests(), r.getAdminNote(), r.getCreatedAt()
        );
    }
}
