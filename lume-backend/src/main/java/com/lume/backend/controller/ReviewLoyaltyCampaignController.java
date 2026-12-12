package com.lume.backend.controller;

import com.lume.backend.repository.CustomerRepository;
import com.lume.backend.security.SecurityUtils;
import com.lume.backend.service.*;
import com.lume.common.dto.ApiResponse;
import com.lume.common.dto.ManagementDtos.RestaurantHomeDto;
import com.lume.common.dto.OperationsDtos.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class ReviewLoyaltyCampaignController {

    private final ReviewService reviewService;
    private final CampaignAndLoyaltyService loyaltyService;
    private final AuditAndNotificationService notificationService;
    private final MenuService menuService;
    private final TableAndQrService tableService;
    private final StaffAndFinanceService staffAndFinanceService;
    private final CustomerRepository customerRepository;

    public ReviewLoyaltyCampaignController(
            ReviewService reviewService,
            CampaignAndLoyaltyService loyaltyService,
            AuditAndNotificationService notificationService,
            MenuService menuService,
            TableAndQrService tableService,
            StaffAndFinanceService staffAndFinanceService,
            CustomerRepository customerRepository
    ) {
        this.reviewService = reviewService;
        this.loyaltyService = loyaltyService;
        this.notificationService = notificationService;
        this.menuService = menuService;
        this.tableService = tableService;
        this.staffAndFinanceService = staffAndFinanceService;
        this.customerRepository = customerRepository;
    }

    private Long currentCustomerId() {
        return customerRepository.findByUserId(SecurityUtils.currentUser().getUserId())
                .map(c -> c.getId()).orElse(null);
    }

    // --- MÜŞTERİ KARŞILAMA ANA SAYFA PAKETİ ---
    @GetMapping("/home")
    public ApiResponse<RestaurantHomeDto> home() {
        Long cid = currentCustomerId();
        Map<String, String> settings = staffAndFinanceService.getAllSettings();
        List<RestaurantReviewDto> reviews = reviewService.listRestaurantReviews();
        double avgRating = reviews.isEmpty() ? 0.0
                : Math.round(reviews.stream().mapToDouble(RestaurantReviewDto::overallRating).average().orElse(0.0) * 100.0) / 100.0;

        return ApiResponse.ok(new RestaurantHomeDto(
                settings.getOrDefault("restaurant.name", "Lumé Restaurant"),
                settings.getOrDefault("restaurant.slogan", "A Taste of Elegance"),
                settings.getOrDefault("restaurant.address", "Bağdat Caddesi No: 248 [DEMO ADRES]"),
                settings.getOrDefault("restaurant.phone", "+90 (216) 555 01 99 [DEMO]"),
                settings.getOrDefault("restaurant.email", "merhaba@lumerestaurant.demo [DEMO]"),
                settings.getOrDefault("restaurant.hours.weekday", "09:00 - 23:30"),
                settings.getOrDefault("restaurant.hours.weekend", "09:00 - 00:30"),
                avgRating, reviews.size(),
                tableService.listSections(),
                menuService.searchProducts(cid, null, null, null, null, true, null, null, null, null, null, null, null, null, "TOP_RATED").stream().limit(6).toList(),
                menuService.searchProducts(cid, null, null, null, null, null, null, null, null, null, null, null, null, null, "BEST_SELLER").stream().limit(6).toList(),
                menuService.getPersonalizedRecommendations(cid),
                loyaltyService.listActiveCampaigns(),
                reviews.stream().limit(6).toList(),
                cid != null ? loyaltyService.getLoyaltySummary(cid) : null
        ));
    }

    // --- DEĞERLENDİRMELER ---
    @GetMapping("/reviews/products/{productId}")
    public ApiResponse<ProductReviewSummaryDto> productReviews(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "NEWEST") String sortBy
    ) {
        return ApiResponse.ok(reviewService.getProductReviews(productId, sortBy));
    }

    @PostMapping("/reviews/products")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<ProductReviewDto> createProductReview(@RequestBody ProductReviewCreateRequest req) {
        return ApiResponse.ok("Değerlendirmeniz kaydedildi",
                reviewService.createOrUpdateProductReview(req, currentCustomerId()));
    }

    @PutMapping("/reviews/products/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<ProductReviewDto> updateProductReview(@PathVariable Long id, @RequestBody ProductReviewCreateRequest req) {
        return ApiResponse.ok("Değerlendirmeniz güncellendi",
                reviewService.updateOwnProductReview(id, req, currentCustomerId()));
    }

    @PostMapping("/reviews/products/{id}/reply")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ProductReviewDto> replyProductReview(@PathVariable Long id, @RequestBody AdminReplyRequest req) {
        return ApiResponse.ok("Yanıt eklendi", reviewService.replyProductReview(id, req.reply()));
    }

    @GetMapping("/reviews/products/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<List<ProductReviewDto>> myProductReviews() {
        return ApiResponse.ok(reviewService.listCustomerProductReviews(currentCustomerId()));
    }

    @GetMapping("/reviews/products/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<ProductReviewDto>> allProductReviews() {
        return ApiResponse.ok(reviewService.listAllProductReviews());
    }

    @PostMapping("/reviews/restaurant")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<RestaurantReviewDto> createRestaurantReview(@RequestBody RestaurantReviewCreateRequest req) {
        return ApiResponse.ok("Restoran değerlendirmeniz için teşekkür ederiz",
                reviewService.createRestaurantReview(req, currentCustomerId()));
    }

    @GetMapping("/reviews/restaurant")
    public ApiResponse<List<RestaurantReviewDto>> restaurantReviews() {
        return ApiResponse.ok(reviewService.listRestaurantReviews());
    }

    @PostMapping("/reviews/restaurant/{id}/reply")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<RestaurantReviewDto> replyRestaurantReview(@PathVariable Long id, @RequestBody AdminReplyRequest req) {
        return ApiResponse.ok("Yanıt eklendi", reviewService.replyRestaurantReview(id, req.reply()));
    }

    @GetMapping("/reviews/staff")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<StaffReviewDto>> staffReviews() {
        return ApiResponse.ok(reviewService.listStaffReviews());
    }

    // --- SADAKAT & ÖDÜLLER ---
    @GetMapping("/loyalty/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<LoyaltyAccountDto> myLoyalty() {
        return ApiResponse.ok(loyaltyService.getLoyaltySummary(currentCustomerId()));
    }

    @PostMapping("/loyalty/redeem/{rewardId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<RewardRedemptionDto> redeemReward(@PathVariable Long rewardId) {
        return ApiResponse.ok("Ödülünüz tanımlandı", loyaltyService.redeemReward(currentCustomerId(), rewardId));
    }

    @GetMapping("/loyalty/levels")
    public ApiResponse<List<MembershipLevelDto>> membershipLevels() {
        return ApiResponse.ok(loyaltyService.listMembershipLevels());
    }

    @PutMapping("/loyalty/levels/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<MembershipLevelDto> updateLevel(@PathVariable Long id, @RequestBody MembershipLevelDto dto) {
        return ApiResponse.ok("Üyelik seviyesi güncellendi", loyaltyService.updateMembershipLevel(id, dto));
    }

    @GetMapping("/loyalty/rewards")
    public ApiResponse<List<RewardDto>> rewards() {
        return ApiResponse.ok(loyaltyService.listAllRewards());
    }

    @PostMapping("/loyalty/rewards")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<RewardDto> saveReward(@RequestBody RewardDto dto) {
        return ApiResponse.ok("Ödül kaydedildi", loyaltyService.saveReward(dto));
    }

    // --- KAMPANYALAR ---
    @GetMapping("/campaigns/active")
    public ApiResponse<List<CampaignDto>> activeCampaigns() {
        return ApiResponse.ok(loyaltyService.listActiveCampaigns());
    }

    @GetMapping("/campaigns")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<CampaignDto>> allCampaigns() {
        return ApiResponse.ok(loyaltyService.listAllCampaigns());
    }

    @PostMapping("/campaigns")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<CampaignDto> saveCampaign(@RequestBody CampaignDto dto) {
        return ApiResponse.ok("Kampanya kaydedildi", loyaltyService.saveCampaign(dto));
    }

    // --- BİLDİRİMLER ---
    @GetMapping("/notifications")
    public ApiResponse<List<NotificationDto>> notifications() {
        var u = SecurityUtils.currentUser();
        return ApiResponse.ok(notificationService.getMyNotifications(u.getUserId(), u.getPrimaryRole().name()));
    }

    @PutMapping("/notifications/{id}/read")
    public ApiResponse<Void> markRead(@PathVariable Long id) {
        var u = SecurityUtils.currentUser();
        notificationService.markAsRead(id, u.getUserId(), u.getPrimaryRole().name());
        return ApiResponse.ok(null);
    }

    @PutMapping("/notifications/read-all")
    public ApiResponse<Void> markAllRead() {
        var u = SecurityUtils.currentUser();
        notificationService.markAllAsRead(u.getUserId(), u.getPrimaryRole().name());
        return ApiResponse.ok(null);
    }
}
