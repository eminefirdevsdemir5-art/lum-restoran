package com.lume.common.dto;

import com.lume.common.enums.DomainEnums.*;
import com.lume.common.enums.RoleName;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

public final class ManagementDtos {
    private ManagementDtos() {}

    // --- STOK VE TEDARİKÇİ ---
    public record SupplierDto(
            Long id, String name, String contactPerson, String phone, String email,
            String address, String taxNumber, boolean active, String notes
    ) {}

    public record InventoryItemDto(
            Long ingredientId,
            String code,
            String name,
            String unit,
            BigDecimal unitCost,
            Long supplierId,
            String supplierName,
            LocalDate expiryDate,
            BigDecimal quantity,
            BigDecimal minThreshold,
            boolean critical,
            LocalDateTime lastRestockedAt
    ) {}

    public record StockAdjustRequest(
            Long ingredientId,
            StockTransactionType transactionType,
            BigDecimal quantityChange,
            BigDecimal unitCost,
            String notes
    ) {}

    public record IngredientSaveRequest(
            String code,
            String name,
            String unit,
            BigDecimal unitCost,
            Long supplierId,
            LocalDate expiryDate,
            BigDecimal initialQuantity,
            BigDecimal minThreshold
    ) {}

    public record StockTransactionDto(
            Long id,
            Long ingredientId,
            String ingredientName,
            String unit,
            StockTransactionType transactionType,
            BigDecimal quantityChange,
            BigDecimal balanceAfter,
            BigDecimal unitCost,
            String referenceType,
            Long referenceId,
            String performedBy,
            String notes,
            LocalDateTime createdAt
    ) {}

    // --- PERSONEL VE VARDİYA ---
    public record EmployeeDto(
            Long id,
            Long userId,
            String username,
            String firstName,
            String lastName,
            String email,
            String phone,
            RoleName role,
            String employeeCode,
            String jobTitle,
            String department,
            BigDecimal monthlySalary,
            LocalDate hireDate,
            boolean active,
            String assignedSectionName,
            long completedOrders,
            double averageServiceMinutes,
            double averageCustomerRating
    ) {}

    public record EmployeeCreateRequest(
            String username,
            String password,
            String firstName,
            String lastName,
            String email,
            String phone,
            RoleName role,
            String employeeCode,
            String jobTitle,
            String department,
            BigDecimal monthlySalary,
            LocalDate hireDate,
            String assignedSectionName
    ) {}

    public record ShiftDto(
            Long id,
            Long employeeId,
            String employeeName,
            String department,
            LocalDate shiftDate,
            LocalTime startTime,
            LocalTime endTime,
            String sectionName,
            String status,
            String notes
    ) {}

    public record ShiftSaveRequest(
            Long employeeId,
            LocalDate shiftDate,
            LocalTime startTime,
            LocalTime endTime,
            String sectionName,
            String status,
            String notes
    ) {}

    // --- GELİR / GİDER ---
    public record ExpenseDto(
            Long id,
            String dedupKey,
            ExpenseCategory category,
            String categoryLabel,
            String title,
            BigDecimal amount,
            LocalDate expenseDate,
            Long supplierId,
            String supplierName,
            Long employeeId,
            String employeeName,
            String notes,
            String recordedBy
    ) {}

    public record ExpenseSaveRequest(
            String dedupKey,
            ExpenseCategory category,
            String title,
            BigDecimal amount,
            LocalDate expenseDate,
            Long supplierId,
            Long employeeId,
            String notes
    ) {}

    public record OtherIncomeDto(
            Long id,
            String dedupKey,
            String category,
            String title,
            BigDecimal amount,
            LocalDate incomeDate,
            String notes,
            String recordedBy
    ) {}

    public record OtherIncomeSaveRequest(
            String dedupKey,
            String category,
            String title,
            BigDecimal amount,
            LocalDate incomeDate,
            String notes
    ) {}

    public record FinanceSummaryDto(
            BigDecimal salesRevenue,
            BigDecimal otherIncomeTotal,
            BigDecimal totalRevenue,
            BigDecimal totalExpenses,
            BigDecimal netProfit,
            String profitDisclaimer,
            Map<String, BigDecimal> expensesByCategory
    ) {}

    // --- MÜŞTERİ LİSTESİ (ADMIN) ---
    public record CustomerSummaryDto(
            Long customerId,
            Long userId,
            String fullName,
            String username,
            String email,
            String phone,
            String membershipLevel,
            int availablePoints,
            int lifetimePoints,
            long orderCount,
            BigDecimal totalSpent,
            boolean demo
    ) {}

    // --- 28 ANALİZ VE DASHBOARD ---
    public record NamedValueDto(String label, double value, BigDecimal amount, String extraInfo) {}

    public record DashboardKpiDto(
            BigDecimal dailyRevenue,
            Double dailyRevenueChangePct,
            BigDecimal monthlyRevenue,
            Double monthlyRevenueChangePct,
            long totalCustomers,
            long activeOrders,
            long occupiedTables,
            long availableTables,
            long pendingReservations,
            double averageCustomerRating,
            long criticalStockCount,
            BigDecimal monthlyNetProfit,
            Double monthlyNetProfitChangePct,
            String netProfitNote
    ) {}

    public record AnalyticsBundleDto(
            DashboardKpiDto kpis,
            List<NamedValueDto> dailyRevenueSeries,          // 1. Günlük gelir
            List<NamedValueDto> weeklyRevenueSeries,         // 2. Haftalık gelir
            List<NamedValueDto> monthlyRevenueSeries,        // 3. Aylık gelir
            List<NamedValueDto> yearlyRevenueSeries,         // 4. Yıllık gelir
            List<NamedValueDto> incomeVsExpenseSeries,       // 5. Gelir-gider karşılaştırması
            List<NamedValueDto> netProfitSeries,             // 6. Net kâr grafiği
            List<NamedValueDto> topSellingProducts,          // 7. En çok satılan yemekler
            List<NamedValueDto> leastSellingProducts,        // 8. En az satılan yemekler
            List<NamedValueDto> highestRatedProducts,        // 9. En yüksek puanlı yemekler
            List<NamedValueDto> lowestRatedProducts,         // 10. En düşük puanlı yemekler
            List<NamedValueDto> busiestDays,                 // 11. En yoğun günler
            List<NamedValueDto> busiestHours,                // 12. En yoğun saatler
            BigDecimal averageCustomerSpend,                 // 13. Ortalama müşteri harcaması
            double averageTableUsageMinutes,                 // 14. Ortalama masa kullanım süresi
            NamedValueDto mostPreferredTable,                // 15. En çok tercih edilen masa
            NamedValueDto leastPreferredTable,               // 16. En az tercih edilen masa
            List<NamedValueDto> sectionPreferenceRates,      // 17. Salon/Bahçe/Teras tercih oranları
            List<NamedValueDto> revenueBySection,            // 18. Bölümlere göre gelir
            List<NamedValueDto> satisfactionBySection,       // 19. Bölümlere göre müşteri memnuniyeti
            List<NamedValueDto> staffPerformance,            // 20. Personel performansı
            List<NamedValueDto> monthlySatisfactionTrend,    // 21. Aylık memnuniyet değişimi
            List<NamedValueDto> starDistribution,            // 22. Yıldız puanı dağılımı
            List<NamedValueDto> topCampaigns,                // 23. En çok kullanılan kampanyalar
            List<NamedValueDto> loyaltyTierDistribution,     // 24. Sadakat seviyesi dağılımı
            List<NamedValueDto> topRewards,                  // 25. En çok kullanılan ödüller
            List<NamedValueDto> newVsReturningCustomers,     // 26. Yeni ve tekrar gelen müşteri oranı
            double averageOrderPrepMinutes,                  // 27. Ortalama sipariş hazırlanma süresi
            double reservationCancellationRatePct,           // 28. Rezervasyon iptal oranı
            Map<String, String> monthEndExecutiveAnswers     // Ay sonu 8 yönetici sorusu
    ) {}

    public record KitchenStatsDto(
            long completedToday,
            double averagePrepMinutesToday,
            long activeNewCount,
            long activePreparingCount,
            long activeReadyCount,
            long delayedCount
    ) {}

    public record RestaurantHomeDto(
            String name,
            String slogan,
            String address,
            String phone,
            String email,
            String weekdayHours,
            String weekendHours,
            double averageRestaurantRating,
            long totalReviews,
            List<TableDtos.SectionDto> sections,
            List<MenuDtos.ProductDto> chefRecommendations,
            List<MenuDtos.ProductDto> popularProducts,
            List<MenuDtos.ProductDto> personalizedRecommendations,
            List<OperationsDtos.CampaignDto> activeCampaigns,
            List<OperationsDtos.RestaurantReviewDto> recentReviews,
            OperationsDtos.LoyaltyAccountDto loyaltySummary
    ) {}
}
