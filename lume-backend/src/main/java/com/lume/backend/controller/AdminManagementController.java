package com.lume.backend.controller;

import com.lume.backend.security.SecurityUtils;
import com.lume.backend.service.*;
import com.lume.common.dto.ApiResponse;
import com.lume.common.dto.ManagementDtos.*;
import com.lume.common.enums.DomainEnums.ReportType;
import com.lume.common.enums.RoleName;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class AdminManagementController {

    private final InventoryService inventoryService;
    private final StaffAndFinanceService staffAndFinanceService;
    private final AnalyticsService analyticsService;
    private final ReportExportService reportExportService;

    public AdminManagementController(
            InventoryService inventoryService,
            StaffAndFinanceService staffAndFinanceService,
            AnalyticsService analyticsService,
            ReportExportService reportExportService
    ) {
        this.inventoryService = inventoryService;
        this.staffAndFinanceService = staffAndFinanceService;
        this.analyticsService = analyticsService;
        this.reportExportService = reportExportService;
    }

    // --- STOK VE TEDARİKÇİ ---
    @GetMapping("/admin/inventory")
    @PreAuthorize("hasAnyRole('ADMIN', 'KITCHEN')")
    public ApiResponse<List<InventoryItemDto>> inventory() {
        return ApiResponse.ok(inventoryService.listInventory());
    }

    @PostMapping("/admin/inventory/ingredients")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<InventoryItemDto> createIngredient(@RequestBody IngredientSaveRequest req) {
        return ApiResponse.ok("Malzeme eklendi",
                inventoryService.createIngredient(req, SecurityUtils.currentUser().getUsername()));
    }

    @PostMapping("/admin/inventory/adjust")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<InventoryItemDto> adjustStock(@RequestBody StockAdjustRequest req) {
        return ApiResponse.ok("Stok güncellendi",
                inventoryService.adjustStock(req, SecurityUtils.currentUser().getUsername()));
    }

    @GetMapping("/admin/inventory/transactions")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<StockTransactionDto>> stockTransactions() {
        return ApiResponse.ok(inventoryService.listTransactions());
    }

    @GetMapping("/admin/suppliers")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<SupplierDto>> suppliers() {
        return ApiResponse.ok(inventoryService.listSuppliers());
    }

    @PostMapping("/admin/suppliers")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<SupplierDto> saveSupplier(@RequestBody SupplierDto dto) {
        return ApiResponse.ok("Tedarikçi kaydedildi", inventoryService.saveSupplier(dto));
    }

    // --- PERSONEL & VARDİYA (Maaş yalnızca ADMIN) ---
    @GetMapping("/admin/employees")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    public ApiResponse<List<EmployeeDto>> employees() {
        boolean isAdmin = SecurityUtils.hasRole(RoleName.ADMIN);
        return ApiResponse.ok(staffAndFinanceService.listEmployees(isAdmin));
    }

    @PostMapping("/admin/employees")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<EmployeeDto> createEmployee(@RequestBody EmployeeCreateRequest req) {
        return ApiResponse.ok("Personel hesabı oluşturuldu", staffAndFinanceService.createEmployee(req));
    }

    @PutMapping("/admin/employees/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<EmployeeDto> updateEmployee(@PathVariable Long id, @RequestBody EmployeeDto dto) {
        return ApiResponse.ok("Personel güncellendi", staffAndFinanceService.updateEmployee(id, dto));
    }

    @GetMapping("/admin/shifts")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER', 'KITCHEN')")
    public ApiResponse<List<ShiftDto>> shifts(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ApiResponse.ok(staffAndFinanceService.listShifts(from, to));
    }

    @PostMapping("/admin/shifts")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ShiftDto> saveShift(@RequestBody ShiftSaveRequest req) {
        return ApiResponse.ok("Vardiya kaydedildi", staffAndFinanceService.saveShift(null, req));
    }

    // --- MÜŞTERİLER ---
    @GetMapping("/admin/customers")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<CustomerSummaryDto>> customers() {
        return ApiResponse.ok(staffAndFinanceService.listCustomers());
    }

    // --- GELİR & GİDER ---
    @GetMapping("/admin/finance/summary")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<FinanceSummaryDto> financeSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ApiResponse.ok(staffAndFinanceService.getFinanceSummary(from, to));
    }

    @GetMapping("/admin/finance/expenses")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<ExpenseDto>> expenses(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ApiResponse.ok(staffAndFinanceService.listExpenses(from, to));
    }

    @PostMapping("/admin/finance/expenses")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ExpenseDto> saveExpense(@RequestBody ExpenseSaveRequest req) {
        return ApiResponse.ok("Gider kaydedildi",
                staffAndFinanceService.saveExpense(null, req, SecurityUtils.currentUser().getUsername()));
    }

    @GetMapping("/admin/finance/other-income")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<OtherIncomeDto>> otherIncome(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ApiResponse.ok(staffAndFinanceService.listOtherIncome(from, to));
    }

    @PostMapping("/admin/finance/other-income")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<OtherIncomeDto> saveOtherIncome(@RequestBody OtherIncomeSaveRequest req) {
        return ApiResponse.ok("Diğer gelir kaydedildi",
                staffAndFinanceService.saveOtherIncome(null, req, SecurityUtils.currentUser().getUsername()));
    }

    // --- AYARLAR ---
    @GetMapping("/admin/settings")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Map<String, String>> settings() {
        return ApiResponse.ok(staffAndFinanceService.getAllSettings());
    }

    @PutMapping("/admin/settings")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Map<String, String>> updateSettings(@RequestBody Map<String, String> updates) {
        return ApiResponse.ok("Restoran ayarları güncellendi", staffAndFinanceService.updateSettings(updates));
    }

    // --- 28 ANALİZ & DASHBOARD ---
    @GetMapping("/admin/analytics")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AnalyticsBundleDto> analytics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ApiResponse.ok(analyticsService.computeAnalytics(from, to));
    }

    // --- 15 PDF & EXCEL RAPOR ---
    @GetMapping("/reports/{reportType}/pdf")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> exportPdf(
            @PathVariable ReportType reportType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        byte[] pdf = reportExportService.exportPdf(reportType, from, to);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=lume_" + reportType.name().toLowerCase() + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/reports/{reportType}/excel")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> exportExcel(
            @PathVariable ReportType reportType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        byte[] xlsx = reportExportService.exportExcel(reportType, from, to);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=lume_" + reportType.name().toLowerCase() + ".xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(xlsx);
    }
}
