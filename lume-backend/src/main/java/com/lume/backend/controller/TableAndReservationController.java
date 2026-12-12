package com.lume.backend.controller;

import com.lume.backend.repository.CustomerRepository;
import com.lume.backend.security.SecurityUtils;
import com.lume.backend.service.ReservationService;
import com.lume.backend.service.TableAndQrService;
import com.lume.common.dto.ApiResponse;
import com.lume.common.dto.OperationsDtos.*;
import com.lume.common.dto.TableDtos.*;
import com.lume.common.enums.DomainEnums.ReservationStatus;
import com.lume.common.enums.RoleName;
import com.lume.common.enums.TableStatus;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class TableAndReservationController {

    private final TableAndQrService tableService;
    private final ReservationService reservationService;
    private final CustomerRepository customerRepository;

    public TableAndReservationController(
            TableAndQrService tableService,
            ReservationService reservationService,
            CustomerRepository customerRepository
    ) {
        this.tableService = tableService;
        this.reservationService = reservationService;
        this.customerRepository = customerRepository;
    }

    @GetMapping("/sections")
    public ApiResponse<List<SectionDto>> sections() {
        return ApiResponse.ok(tableService.listSections());
    }

    @GetMapping("/tables")
    public ApiResponse<List<TableDto>> tables(@RequestParam(required = false) Long sectionId) {
        return ApiResponse.ok(tableService.listTables(sectionId));
    }

    @GetMapping("/tables/{id}")
    public ApiResponse<TableDto> tableDetail(@PathVariable Long id) {
        return ApiResponse.ok(tableService.getTable(id));
    }

    @PostMapping("/tables/{id}/open")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER', 'CUSTOMER')")
    public ApiResponse<TableDto> openTable(@PathVariable Long id, @RequestBody(required = false) TableOpenRequest req) {
        return ApiResponse.ok("Masa açıldı", tableService.openTable(id, req));
    }

    @PostMapping("/tables/{id}/close")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    public ApiResponse<TableDto> closeTable(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean force) {
        return ApiResponse.ok("Masa kapatıldı", tableService.closeTable(id, force));
    }

    @PutMapping("/tables/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    public ApiResponse<TableDto> changeStatus(@PathVariable Long id, @RequestParam TableStatus status) {
        return ApiResponse.ok("Masa durumu güncellendi", tableService.updateStatus(id, status));
    }

    @PutMapping("/tables/{id}/assign-waiter")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    public ApiResponse<TableDto> assignWaiter(@PathVariable Long id, @RequestParam(required = false) Long employeeId) {
        return ApiResponse.ok("Garson atandı", tableService.assignWaiter(id, employeeId));
    }

    @PostMapping("/tables/{id}/transfer")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    public ApiResponse<TableDto> transferTable(@PathVariable Long id, @RequestBody TableTransferRequest req) {
        return ApiResponse.ok("Masa taşındı", tableService.transferTable(id, req.targetTableId()));
    }

    @PostMapping("/tables/{id}/merge")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    public ApiResponse<TableDto> mergeTables(@PathVariable Long id, @RequestBody TableMergeRequest req) {
        return ApiResponse.ok("Masalar birleştirildi", tableService.mergeTables(id, req.childTableIds()));
    }

    @PostMapping("/tables")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<TableDto> createTable(@RequestBody TableCreateRequest req) {
        return ApiResponse.ok("Yeni masa eklendi", tableService.createTable(req));
    }

    @PutMapping("/tables/{id}/layout")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<TableDto> updateLayout(@PathVariable Long id, @RequestBody TableLayoutUpdateRequest req) {
        return ApiResponse.ok("Masa yerleşimi kaydedildi", tableService.updateLayout(id, req));
    }

    @GetMapping("/tables/{id}/qr")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    public ApiResponse<QrInfoDto> tableQr(@PathVariable Long id) {
        return ApiResponse.ok(tableService.generateTableQr(id));
    }

    @GetMapping(value = "/tables/{id}/qr.png", produces = MediaType.IMAGE_PNG_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    public ResponseEntity<byte[]> tableQrPng(@PathVariable Long id) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(tableService.generateTableQrBytes(id));
    }

    // --- REZERVASYON ---
    @GetMapping("/reservations/available-tables")
    public ApiResponse<List<TableDto>> availableTables(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime time,
            @RequestParam(defaultValue = "2") int guestCount,
            @RequestParam(required = false) Long sectionId
    ) {
        return ApiResponse.ok(reservationService.findAvailableTables(date, time, guestCount, sectionId));
    }

    @PostMapping("/reservations")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'WAITER')")
    public ApiResponse<ReservationDto> createReservation(@RequestBody ReservationCreateRequest req) {
        Long userId = SecurityUtils.currentUser().getUserId();
        Long customerId = customerRepository.findByUserId(userId).map(c -> c.getId())
                .orElseGet(() -> customerRepository.findAll().stream().findFirst().map(c -> c.getId()).orElseThrow());
        return ApiResponse.ok("Rezervasyon oluşturuldu", reservationService.createReservation(req, customerId));
    }

    @GetMapping("/reservations/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<List<ReservationDto>> myReservations() {
        Long customerId = customerRepository.findByUserId(SecurityUtils.currentUser().getUserId())
                .map(c -> c.getId()).orElseThrow();
        return ApiResponse.ok(reservationService.listCustomerReservations(customerId));
    }

    @GetMapping("/reservations")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    public ApiResponse<List<ReservationDto>> allReservations(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ApiResponse.ok(reservationService.listAllReservations(from, to));
    }

    @PutMapping("/reservations/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER', 'CUSTOMER')")
    public ApiResponse<ReservationDto> updateReservationStatus(
            @PathVariable Long id,
            @RequestParam ReservationStatus status,
            @RequestParam(required = false) String note
    ) {
        var u = SecurityUtils.currentUser();
        return ApiResponse.ok("Rezervasyon güncellendi",
                reservationService.updateStatus(id, status, note, u.getUserId(), u.getPrimaryRole()));
    }
}
