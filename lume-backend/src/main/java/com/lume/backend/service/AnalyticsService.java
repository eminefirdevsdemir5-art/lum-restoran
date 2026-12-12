package com.lume.backend.service;

import com.lume.backend.entity.*;
import com.lume.backend.repository.*;
import com.lume.common.dto.ManagementDtos.*;
import com.lume.common.enums.DomainEnums.ReservationStatus;
import com.lume.common.enums.OrderStatus;
import com.lume.common.enums.TableStatus;
import com.lume.common.utility.TurkishFormatters;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Gerçek MySQL işlemlerinden 28 istatistik, KPI kartları ve ay sonu 8 yönetici sorusunu hesaplar.
 */
@Service
public class AnalyticsService {

    private static final String[] TR_DAYS = {"", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar"};

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final TableSessionRepository tableSessionRepository;
    private final RestaurantTableRepository tableRepository;
    private final ReservationRepository reservationRepository;
    private final CustomerRepository customerRepository;
    private final RestaurantReviewRepository restaurantReviewRepository;
    private final StaffReviewRepository staffReviewRepository;
    private final EmployeeRepository employeeRepository;
    private final ExpenseRepository expenseRepository;
    private final OtherIncomeRepository otherIncomeRepository;
    private final CampaignRepository campaignRepository;
    private final LoyaltyAccountRepository loyaltyAccountRepository;
    private final RewardRedemptionRepository rewardRedemptionRepository;
    private final InventoryService inventoryService;

    public AnalyticsService(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            ProductRepository productRepository,
            TableSessionRepository tableSessionRepository,
            RestaurantTableRepository tableRepository,
            ReservationRepository reservationRepository,
            CustomerRepository customerRepository,
            RestaurantReviewRepository restaurantReviewRepository,
            StaffReviewRepository staffReviewRepository,
            EmployeeRepository employeeRepository,
            ExpenseRepository expenseRepository,
            OtherIncomeRepository otherIncomeRepository,
            CampaignRepository campaignRepository,
            LoyaltyAccountRepository loyaltyAccountRepository,
            RewardRedemptionRepository rewardRedemptionRepository,
            InventoryService inventoryService
    ) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.tableSessionRepository = tableSessionRepository;
        this.tableRepository = tableRepository;
        this.reservationRepository = reservationRepository;
        this.customerRepository = customerRepository;
        this.restaurantReviewRepository = restaurantReviewRepository;
        this.staffReviewRepository = staffReviewRepository;
        this.employeeRepository = employeeRepository;
        this.expenseRepository = expenseRepository;
        this.otherIncomeRepository = otherIncomeRepository;
        this.campaignRepository = campaignRepository;
        this.loyaltyAccountRepository = loyaltyAccountRepository;
        this.rewardRedemptionRepository = rewardRedemptionRepository;
        this.inventoryService = inventoryService;
    }

    public AnalyticsBundleDto computeAnalytics(LocalDate fromDate, LocalDate toDate) {
        LocalDate end = toDate != null ? toDate : LocalDate.now();
        LocalDate start = fromDate != null ? fromDate : end.minusMonths(6);
        LocalDateTime startDt = start.atStartOfDay();
        LocalDateTime endDt = end.atTime(23, 59, 59);

        List<Payment> payments = paymentRepository.findByStatusAndPaidAtBetweenOrderByPaidAtDesc("COMPLETED", startDt, endDt);
        List<Order> orders = orderRepository.findByOrderedAtBetweenOrderByOrderedAtDesc(startDt, endDt);
        List<Order> validOrders = orders.stream().filter(o -> o.getStatus() != OrderStatus.CANCELLED).toList();
        List<Long> validOrderIds = validOrders.stream().map(Order::getId).toList();
        List<OrderItem> orderItems = validOrderIds.isEmpty() ? List.of() : orderItemRepository.findByOrderIdIn(validOrderIds);
        List<TableSession> sessions = tableSessionRepository.findByOpenedAtBetween(startDt, endDt);
        List<Expense> expenses = expenseRepository.findByExpenseDateBetweenOrderByExpenseDateDesc(start, end);
        List<OtherIncome> otherIncomes = otherIncomeRepository.findByIncomeDateBetweenOrderByIncomeDateDesc(start, end);
        List<RestaurantReview> restReviews = restaurantReviewRepository.findByCreatedAtBetween(startDt, endDt);
        List<Reservation> reservations = reservationRepository.findByReservationDateBetweenOrderByReservationDateDescStartTimeAsc(start, end);

        DashboardKpiDto kpis = buildKpis();

        // 1. Günlük gelir (son 14 gün)
        Map<LocalDate, BigDecimal> dailyMap = new TreeMap<>();
        LocalDate dStart = end.minusDays(13).isBefore(start) ? start : end.minusDays(13);
        for (LocalDate d = dStart; !d.isAfter(end); d = d.plusDays(1)) dailyMap.put(d, BigDecimal.ZERO);
        for (Payment p : payments) {
            LocalDate pd = p.getPaidAt().toLocalDate();
            if (dailyMap.containsKey(pd)) dailyMap.merge(pd, p.getAmount(), BigDecimal::add);
        }
        List<NamedValueDto> dailySeries = dailyMap.entrySet().stream()
                .map(e -> new NamedValueDto(e.getKey().format(DateTimeFormatter.ofPattern("dd.MM")),
                        e.getValue().doubleValue(), e.getValue(), ""))
                .toList();

        // 2. Haftalık gelir
        Map<String, BigDecimal> weeklyMap = new LinkedHashMap<>();
        WeekFields wf = WeekFields.ISO;
        payments.stream().sorted(Comparator.comparing(Payment::getPaidAt)).forEach(p -> {
            LocalDate d = p.getPaidAt().toLocalDate();
            String key = d.getYear() + "-H" + String.format("%02d", d.get(wf.weekOfWeekBasedYear()));
            weeklyMap.merge(key, p.getAmount(), BigDecimal::add);
        });
        List<NamedValueDto> weeklySeries = weeklyMap.entrySet().stream()
                .map(e -> new NamedValueDto(e.getKey(), e.getValue().doubleValue(), e.getValue(), "")).toList();

        // 3. Aylık gelir, 5. Gelir-Gider, 6. Net Kâr
        Map<YearMonth, BigDecimal> monthRev = new TreeMap<>();
        Map<YearMonth, BigDecimal> monthExp = new TreeMap<>();
        YearMonth ym = YearMonth.from(start);
        YearMonth ymEnd = YearMonth.from(end);
        while (!ym.isAfter(ymEnd)) {
            monthRev.put(ym, BigDecimal.ZERO);
            monthExp.put(ym, BigDecimal.ZERO);
            ym = ym.plusMonths(1);
        }
        for (Payment p : payments) monthRev.merge(YearMonth.from(p.getPaidAt()), p.getAmount(), BigDecimal::add);
        for (OtherIncome oi : otherIncomes) monthRev.merge(YearMonth.from(oi.getIncomeDate()), oi.getAmount(), BigDecimal::add);
        for (Expense ex : expenses) monthExp.merge(YearMonth.from(ex.getExpenseDate()), ex.getAmount(), BigDecimal::add);

        DateTimeFormatter ymFmt = DateTimeFormatter.ofPattern("MM.yyyy");
        List<NamedValueDto> monthlySeries = monthRev.entrySet().stream()
                .map(e -> new NamedValueDto(e.getKey().format(ymFmt), e.getValue().doubleValue(), e.getValue(), "")).toList();
        List<NamedValueDto> incomeVsExpSeries = monthRev.keySet().stream()
                .map(m -> new NamedValueDto(m.format(ymFmt), monthRev.get(m).doubleValue(), monthExp.get(m),
                        "Gelir: " + TurkishFormatters.formatCurrencyCompact(monthRev.get(m))
                                + " / Gider: " + TurkishFormatters.formatCurrencyCompact(monthExp.get(m))))
                .toList();
        List<NamedValueDto> netProfitSeries = monthRev.keySet().stream()
                .map(m -> {
                    BigDecimal net = monthRev.get(m).subtract(monthExp.get(m));
                    return new NamedValueDto(m.format(ymFmt), net.doubleValue(), net, "");
                }).toList();

        // 4. Yıllık gelir
        Map<Integer, BigDecimal> yearlyMap = new TreeMap<>();
        for (Payment p : payments) yearlyMap.merge(p.getPaidAt().getYear(), p.getAmount(), BigDecimal::add);
        List<NamedValueDto> yearlySeries = yearlyMap.entrySet().stream()
                .map(e -> new NamedValueDto(String.valueOf(e.getKey()), e.getValue().doubleValue(), e.getValue(), "")).toList();

        // 7 & 8. En çok / En az satılan yemekler
        Map<String, Integer> prodQty = new HashMap<>();
        Map<String, BigDecimal> prodRev = new HashMap<>();
        for (OrderItem oi : orderItems) {
            prodQty.merge(oi.getItemNameSnapshot(), oi.getQuantity(), Integer::sum);
            prodRev.merge(oi.getItemNameSnapshot(), oi.getLineTotal(), BigDecimal::add);
        }
        List<NamedValueDto> topSelling = prodQty.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(10)
                .map(e -> new NamedValueDto(e.getKey(), e.getValue(), prodRev.getOrDefault(e.getKey(), BigDecimal.ZERO), e.getValue() + " adet"))
                .toList();
        List<NamedValueDto> leastSelling = prodQty.entrySet().stream()
                .sorted(Map.Entry.comparingByValue())
                .limit(10)
                .map(e -> new NamedValueDto(e.getKey(), e.getValue(), prodRev.getOrDefault(e.getKey(), BigDecimal.ZERO), e.getValue() + " adet"))
                .toList();

        // 9 & 10. En yüksek / En düşük puanlı yemekler (yalnızca gerçek değerlendirmesi olanlar)
        List<Product> ratedProducts = productRepository.findByComboComponentOnlyFalseOrderByCategoryIdAscIdAsc().stream()
                .filter(p -> p.getReviewCount() > 0).toList();
        List<NamedValueDto> highestRated = ratedProducts.stream()
                .sorted(Comparator.comparingDouble(Product::getAverageRating).reversed())
                .limit(10)
                .map(p -> new NamedValueDto(p.getName(), p.getAverageRating(), p.getPrice(), p.getReviewCount() + " yorum"))
                .toList();
        List<NamedValueDto> lowestRated = ratedProducts.stream()
                .sorted(Comparator.comparingDouble(Product::getAverageRating))
                .limit(10)
                .map(p -> new NamedValueDto(p.getName(), p.getAverageRating(), p.getPrice(), p.getReviewCount() + " yorum"))
                .toList();

        // 11. En yoğun günler
        Map<Integer, Long> dayCount = new TreeMap<>();
        for (int i = 1; i <= 7; i++) dayCount.put(i, 0L);
        for (Order o : validOrders) dayCount.merge(o.getOrderedAt().getDayOfWeek().getValue(), 1L, Long::sum);
        List<NamedValueDto> busiestDays = dayCount.entrySet().stream()
                .map(e -> new NamedValueDto(TR_DAYS[e.getKey()], e.getValue(), BigDecimal.ZERO, e.getValue() + " sipariş")).toList();

        // 12. En yoğun saatler
        Map<Integer, Long> hourCount = new TreeMap<>();
        for (int h = 9; h <= 23; h++) hourCount.put(h, 0L);
        for (Order o : validOrders) {
            int hr = o.getOrderedAt().getHour();
            if (hr >= 9 && hr <= 23) hourCount.merge(hr, 1L, Long::sum);
        }
        List<NamedValueDto> busiestHours = hourCount.entrySet().stream()
                .map(e -> new NamedValueDto(String.format("%02d:00", e.getKey()), e.getValue(), BigDecimal.ZERO, e.getValue() + " sipariş")).toList();

        // 13. Ortalama müşteri harcaması
        BigDecimal totalPaid = payments.stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal avgSpend = validOrders.isEmpty() ? BigDecimal.ZERO
                : totalPaid.divide(BigDecimal.valueOf(validOrders.size()), 2, RoundingMode.HALF_UP);

        // 14. Ortalama masa kullanım süresi (tamamlanan oturumlar)
        List<TableSession> closedSessions = sessions.stream().filter(s -> s.getClosedAt() != null).toList();
        double avgUsageMin = closedSessions.stream()
                .mapToLong(s -> Math.max(5, Duration.between(s.getOpenedAt(), s.getClosedAt()).toMinutes()))
                .average().orElse(0.0);

        // 15 & 16. En çok / En az tercih edilen masa (tamamlanan oturumlar üzerinden)
        List<TableSession> preferenceBasis = closedSessions.isEmpty() ? sessions : closedSessions;
        Map<String, Long> tableCounts = new LinkedHashMap<>();
        for (RestaurantTable t : tableRepository.findByActiveTrueOrderBySectionIdAscTableNumberAsc()) {
            tableCounts.put(t.getTableCode() + " (" + t.getSection().getName() + ")", 0L);
        }
        for (TableSession s : preferenceBasis) {
            String key = s.getTable().getTableCode() + " (" + s.getTable().getSection().getName() + ")";
            tableCounts.merge(key, 1L, Long::sum);
        }
        NamedValueDto mostTable = tableCounts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(e -> new NamedValueDto(e.getKey(), e.getValue(), BigDecimal.ZERO, e.getValue() + " oturum"))
                .orElse(new NamedValueDto("-", 0, BigDecimal.ZERO, ""));
        NamedValueDto leastTable = tableCounts.entrySet().stream()
                .min(Map.Entry.comparingByValue())
                .map(e -> new NamedValueDto(e.getKey(), e.getValue(), BigDecimal.ZERO, e.getValue() + " oturum"))
                .orElse(new NamedValueDto("-", 0, BigDecimal.ZERO, ""));

        // 17. Salon, Bahçe, Teras tercih oranları
        Map<String, Long> secSessions = new LinkedHashMap<>();
        secSessions.put("Salon", 0L);
        secSessions.put("Bahçe", 0L);
        secSessions.put("Teras", 0L);
        for (TableSession s : preferenceBasis) secSessions.merge(s.getTable().getSection().getName(), 1L, Long::sum);
        long totalSecSessions = Math.max(1, secSessions.values().stream().mapToLong(Long::longValue).sum());
        List<NamedValueDto> sectionPrefRates = secSessions.entrySet().stream()
                .map(e -> {
                    double pct = Math.round((e.getValue() * 1000.0) / totalSecSessions) / 10.0;
                    return new NamedValueDto(e.getKey(), pct, BigDecimal.valueOf(e.getValue()), "%" + pct + " (" + e.getValue() + " oturum)");
                }).toList();

        // 18. Bölümlere göre gelir
        Map<String, BigDecimal> secRev = new LinkedHashMap<>();
        secRev.put("Salon", BigDecimal.ZERO);
        secRev.put("Bahçe", BigDecimal.ZERO);
        secRev.put("Teras", BigDecimal.ZERO);
        for (Payment p : payments) secRev.merge(p.getOrder().getTable().getSection().getName(), p.getAmount(), BigDecimal::add);
        List<NamedValueDto> revenueBySection = secRev.entrySet().stream()
                .map(e -> new NamedValueDto(e.getKey(), e.getValue().doubleValue(), e.getValue(), TurkishFormatters.formatCurrencyCompact(e.getValue()))).toList();

        // 19. Bölümlere göre müşteri memnuniyeti
        Map<String, List<Double>> secRatings = new LinkedHashMap<>();
        for (RestaurantReview r : restReviews) {
            String sName = r.getSection() != null ? r.getSection().getName() : "Genel";
            secRatings.computeIfAbsent(sName, k -> new ArrayList<>()).add(r.getOverallRating());
        }
        List<NamedValueDto> satisfactionBySection = secRatings.entrySet().stream()
                .map(e -> {
                    double avg = Math.round(e.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0.0) * 100.0) / 100.0;
                    return new NamedValueDto(e.getKey(), avg, BigDecimal.ZERO, e.getValue().size() + " yorum");
                }).toList();

        // 20. Personel performansı
        List<StaffReview> allStaffReviews = staffReviewRepository.findAllByOrderByCreatedAtDesc();
        Map<Long, List<Integer>> staffStars = new HashMap<>();
        for (StaffReview sr : allStaffReviews) {
            staffStars.computeIfAbsent(sr.getEmployee().getId(), k -> new ArrayList<>()).add(sr.getRating());
        }
        List<NamedValueDto> staffPerf = employeeRepository.findByActiveTrueOrderByIdAsc().stream()
                .filter(e -> "Servis".equalsIgnoreCase(e.getDepartment()) || e.getJobTitle().toLowerCase().contains("garson"))
                .map(emp -> {
                    long ordCnt = validOrders.stream().filter(o -> o.getWaiter() != null && o.getWaiter().getId().equals(emp.getId())).count();
                    List<Integer> stars = staffStars.getOrDefault(emp.getId(), List.of());
                    double avg = stars.isEmpty() ? 0.0 : Math.round(stars.stream().mapToInt(Integer::intValue).average().orElse(0.0) * 100.0) / 100.0;
                    return new NamedValueDto(emp.getUser().getFullName(), avg, BigDecimal.valueOf(ordCnt),
                            ordCnt + " sipariş • " + avg + "★ (" + stars.size() + " yorum)");
                }).toList();

        // 21. Müşteri memnuniyetinin aylık değişimi
        Map<YearMonth, List<Double>> monthlySatMap = new TreeMap<>();
        for (RestaurantReview r : restReviews) {
            monthlySatMap.computeIfAbsent(YearMonth.from(r.getCreatedAt()), k -> new ArrayList<>()).add(r.getOverallRating());
        }
        List<NamedValueDto> monthlySat = monthlySatMap.entrySet().stream()
                .map(e -> {
                    double avg = Math.round(e.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0.0) * 100.0) / 100.0;
                    return new NamedValueDto(e.getKey().format(ymFmt), avg, BigDecimal.ZERO, e.getValue().size() + " yorum");
                }).toList();

        // 22. Yıldız puanı dağılımı
        Map<Integer, Long> starMap = new LinkedHashMap<>();
        for (int s = 5; s >= 1; s--) starMap.put(s, 0L);
        for (RestaurantReview r : restReviews) {
            int rounded = Math.max(1, Math.min(5, (int) Math.round(r.getOverallRating())));
            starMap.merge(rounded, 1L, Long::sum);
        }
        List<NamedValueDto> starDist = starMap.entrySet().stream()
                .map(e -> new NamedValueDto(e.getKey() + " Yıldız", e.getValue(), BigDecimal.ZERO, e.getValue() + " adet")).toList();

        // 23. En çok kullanılan kampanyalar
        List<NamedValueDto> topCampaigns = campaignRepository.findAllByOrderByStartDateDesc().stream()
                .sorted(Comparator.comparingInt(Campaign::getUsageCount).reversed())
                .limit(8)
                .map(c -> new NamedValueDto(c.getName(), c.getUsageCount(), c.getDiscountValue(), c.getUsageCount() + " kullanım")).toList();

        // 24. Sadakat üyelik seviyesi dağılımı
        Map<String, Long> tierMap = new LinkedHashMap<>();
        tierMap.put("Bronze", 0L);
        tierMap.put("Silver", 0L);
        tierMap.put("Gold", 0L);
        tierMap.put("Platinum", 0L);
        for (LoyaltyAccount la : loyaltyAccountRepository.findAll()) {
            tierMap.merge(la.getMembershipLevel().getName(), 1L, Long::sum);
        }
        List<NamedValueDto> tierDist = tierMap.entrySet().stream()
                .map(e -> new NamedValueDto(e.getKey(), e.getValue(), BigDecimal.ZERO, e.getValue() + " üye")).toList();

        // 25. En çok kullanılan ödüller
        Map<String, Long> rewardCounts = new HashMap<>();
        for (RewardRedemption rr : rewardRedemptionRepository.findAllByOrderByRedeemedAtDesc()) {
            rewardCounts.merge(rr.getReward().getName(), 1L, Long::sum);
        }
        List<NamedValueDto> topRewards = rewardCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(e -> new NamedValueDto(e.getKey(), e.getValue(), BigDecimal.ZERO, e.getValue() + " kullanım")).toList();

        // 26. Yeni ve tekrar gelen müşteri oranı
        Map<Long, Long> custOrderCnt = validOrders.stream()
                .filter(o -> o.getCustomer() != null)
                .collect(Collectors.groupingBy(o -> o.getCustomer().getId(), Collectors.counting()));
        long newCust = custOrderCnt.values().stream().filter(c -> c == 1).count();
        long returningCust = custOrderCnt.values().stream().filter(c -> c > 1).count();
        List<NamedValueDto> newVsRet = List.of(
                new NamedValueDto("Tekrar Gelen Müşteri", returningCust, BigDecimal.ZERO, returningCust + " kişi"),
                new NamedValueDto("Yeni Müşteri", newCust, BigDecimal.ZERO, newCust + " kişi")
        );

        // 27. Ortalama sipariş hazırlanma süresi
        double avgPrepMin = validOrders.stream()
                .filter(o -> o.getReadyAt() != null && o.getOrderedAt() != null)
                .mapToLong(o -> Math.max(1, Duration.between(o.getOrderedAt(), o.getReadyAt()).toMinutes()))
                .average().orElse(0.0);

        // 28. Rezervasyon iptal oranı
        long cancelledRes = reservations.stream().filter(r -> r.getStatus() == ReservationStatus.CANCELLED).count();
        double cancelRate = reservations.isEmpty() ? 0.0
                : Math.round((cancelledRes * 1000.0) / reservations.size()) / 10.0;

        // Ay sonu 8 yönetici sorusu
        Map<String, String> answers = new LinkedHashMap<>();
        NamedValueDto topSec = sectionPrefRates.stream().max(Comparator.comparingDouble(NamedValueDto::value)).orElse(null);
        NamedValueDto topRevSec = revenueBySection.stream().max(Comparator.comparingDouble(NamedValueDto::value)).orElse(null);
        NamedValueDto topFood = topSelling.isEmpty() ? null : topSelling.get(0);
        NamedValueDto topRatedFood = highestRated.isEmpty() ? null : highestRated.get(0);
        NamedValueDto topWaiter = staffPerf.stream().max(Comparator.comparingDouble(NamedValueDto::value)).orElse(null);
        NamedValueDto peakHour = busiestHours.stream().max(Comparator.comparingDouble(NamedValueDto::value)).orElse(null);

        answers.put("En çok hangi bölüm tercih edildi?", topSec != null ? topSec.label() + " (" + topSec.extraInfo() + ")" : "-");
        answers.put("En çok hangi masa kullanıldı?", mostTable.label() + " (" + mostTable.extraInfo() + ")");
        answers.put("Hangi bölüm daha fazla gelir getirdi?", topRevSec != null ? topRevSec.label() + " (" + topRevSec.extraInfo() + ")" : "-");
        answers.put("En çok hangi yemek satıldı?", topFood != null ? topFood.label() + " (" + topFood.extraInfo() + ")" : "-");
        answers.put("En yüksek puanı hangi yemek aldı?", topRatedFood != null ? topRatedFood.label() + " (" + topRatedFood.value() + "★)" : "-");
        answers.put("En çok hangi garson olumlu değerlendirme aldı?", topWaiter != null ? topWaiter.label() + " (" + topWaiter.extraInfo() + ")" : "-");
        answers.put("Restoran hangi saatlerde daha yoğundu?", peakHour != null ? peakHour.label() + " (" + peakHour.extraInfo() + ")" : "-");
        answers.put("Aylık net kâr ne kadar oldu?", TurkishFormatters.formatCurrency(kpis.monthlyNetProfit()) + " (Kayıtlı gelir-gider göstergesi)");

        return new AnalyticsBundleDto(
                kpis, dailySeries, weeklySeries, monthlySeries, yearlySeries, incomeVsExpSeries, netProfitSeries,
                topSelling, leastSelling, highestRated, lowestRated, busiestDays, busiestHours,
                avgSpend, Math.round(avgUsageMin * 10.0) / 10.0, mostTable, leastTable,
                sectionPrefRates, revenueBySection, satisfactionBySection, staffPerf,
                monthlySat, starDist, topCampaigns, tierDist, topRewards, newVsRet,
                Math.round(avgPrepMin * 10.0) / 10.0, cancelRate, answers
        );
    }

    public DashboardKpiDto buildKpis() {
        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate prevMonthStart = monthStart.minusMonths(1);
        LocalDate prevMonthEnd = monthStart.minusDays(1);

        BigDecimal dailyRev = sumPayments(today.atStartOfDay(), today.atTime(23, 59, 59));
        BigDecimal prevDailyRev = sumPayments(yesterday.atStartOfDay(), yesterday.atTime(23, 59, 59));

        BigDecimal monthlyRev = sumPayments(monthStart.atStartOfDay(), today.atTime(23, 59, 59));
        BigDecimal prevMonthlyRev = sumPayments(prevMonthStart.atStartOfDay(), prevMonthEnd.atTime(23, 59, 59));

        BigDecimal monthlyOther = otherIncomeRepository.findByIncomeDateBetweenOrderByIncomeDateDesc(monthStart, today)
                .stream().map(OtherIncome::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal monthlyExp = expenseRepository.findByExpenseDateBetweenOrderByExpenseDateDesc(monthStart, today)
                .stream().map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal monthlyNet = monthlyRev.add(monthlyOther).subtract(monthlyExp);

        BigDecimal prevMonthlyOther = otherIncomeRepository.findByIncomeDateBetweenOrderByIncomeDateDesc(prevMonthStart, prevMonthEnd)
                .stream().map(OtherIncome::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal prevMonthlyExp = expenseRepository.findByExpenseDateBetweenOrderByExpenseDateDesc(prevMonthStart, prevMonthEnd)
                .stream().map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal prevMonthlyNet = prevMonthlyRev.add(prevMonthlyOther).subtract(prevMonthlyExp);

        List<RestaurantReview> allRev = restaurantReviewRepository.findAllByOrderByCreatedAtDesc();
        double avgRating = allRev.isEmpty() ? 0.0
                : Math.round(allRev.stream().mapToDouble(RestaurantReview::getOverallRating).average().orElse(0.0) * 100.0) / 100.0;

        return new DashboardKpiDto(
                TurkishFormatters.scale(dailyRev), pctDelta(dailyRev, prevDailyRev),
                TurkishFormatters.scale(monthlyRev), pctDelta(monthlyRev, prevMonthlyRev),
                customerRepository.count(),
                orderRepository.countByStatusIn(List.of(OrderStatus.RECEIVED, OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.PICKED_UP)),
                tableRepository.countByActiveTrueAndStatus(TableStatus.OCCUPIED),
                tableRepository.countByActiveTrueAndStatus(TableStatus.AVAILABLE),
                reservationRepository.countByStatus(ReservationStatus.PENDING),
                avgRating,
                inventoryService.countCriticalStock(),
                TurkishFormatters.scale(monthlyNet), pctDelta(monthlyNet, prevMonthlyNet),
                "Sistemde kayıtlı gelir ve giderlerden hesaplanan işletme göstergesidir."
        );
    }

    private BigDecimal sumPayments(LocalDateTime start, LocalDateTime end) {
        return paymentRepository.findByStatusAndPaidAtBetweenOrderByPaidAtDesc("COMPLETED", start, end)
                .stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Önceki dönem verisi yoksa yanıltıcı yüzde üretmez (null döner).
     */
    private Double pctDelta(BigDecimal current, BigDecimal previous) {
        if (previous == null || previous.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        BigDecimal diff = current.subtract(previous)
                .multiply(BigDecimal.valueOf(100))
                .divide(previous.abs(), 1, RoundingMode.HALF_UP);
        return diff.doubleValue();
    }
}
