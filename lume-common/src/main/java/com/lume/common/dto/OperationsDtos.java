package com.lume.common.dto;

import com.lume.common.enums.DomainEnums.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

public final class OperationsDtos {
    private OperationsDtos() {}

    // --- REZERVASYON ---
    public record ReservationCreateRequest(
            Long sectionId,
            Long tableId,
            LocalDate reservationDate,
            LocalTime startTime,
            int guestCount,
            String occasion,
            String specialRequests
    ) {}

    public record ReservationDto(
            Long id,
            String reservationCode,
            Long customerId,
            String customerName,
            String customerPhone,
            Long sectionId,
            String sectionName,
            Long tableId,
            String tableCode,
            int tableCapacity,
            LocalDate reservationDate,
            LocalTime startTime,
            LocalTime endTime,
            int guestCount,
            ReservationStatus status,
            String occasion,
            String specialRequests,
            String adminNote,
            LocalDateTime createdAt
    ) {}

    // --- DEĞERLENDİRME ---
    public record ProductReviewCreateRequest(
            Long orderItemId,
            int rating,
            String comment,
            List<String> imagePaths
    ) {}

    public record ProductReviewDto(
            Long id,
            Long productId,
            String productName,
            Long customerId,
            String customerDisplayName,
            Long orderItemId,
            int rating,
            String ratingLabel,
            String comment,
            String adminReply,
            LocalDateTime adminRepliedAt,
            List<String> imagePaths,
            LocalDateTime createdAt
    ) {}

    public record ProductReviewSummaryDto(
            Long productId,
            double averageRating,
            long totalReviews,
            Map<Integer, Long> starDistribution,
            List<ProductReviewDto> reviews
    ) {}

    public record RestaurantReviewCreateRequest(
            Long orderId,
            Long sectionId,
            Long waiterEmployeeId,
            Integer waiterRating,
            String waiterComment,
            int foodTasteRating,
            int presentationRating,
            int waiterServiceRating,
            int serviceSpeedRating,
            int cleanlinessRating,
            int atmosphereRating,
            int valueForMoneyRating,
            String comment,
            String suggestionOrComplaint
    ) {}

    public record RestaurantReviewDto(
            Long id,
            String customerDisplayName,
            Long sectionId,
            String sectionName,
            int foodTasteRating,
            int presentationRating,
            int waiterServiceRating,
            int serviceSpeedRating,
            int cleanlinessRating,
            int atmosphereRating,
            int valueForMoneyRating,
            double overallRating,
            String comment,
            String suggestionOrComplaint,
            String adminReply,
            LocalDateTime adminRepliedAt,
            LocalDateTime createdAt
    ) {}

    public record StaffReviewDto(
            Long id,
            Long employeeId,
            String employeeName,
            String customerDisplayName,
            int rating,
            String comment,
            LocalDateTime createdAt
    ) {}

    public record AdminReplyRequest(String reply) {}

    // --- SADAKAT & ÖDÜL ---
    public record MembershipLevelDto(
            Long id,
            String code,
            String name,
            int minLifetimePoints,
            Integer maxLifetimePoints,
            String cardColorHex,
            String accentColorHex,
            String perksSummary
    ) {}

    public record LoyaltyAccountDto(
            Long id,
            Long customerId,
            String customerName,
            String cardNumber,
            MembershipLevelDto currentLevel,
            String nextLevelName,
            int lifetimePoints,
            int availablePoints,
            int pointsToNextLevel,
            double progressToNextLevel,
            List<PointTransactionDto> recentTransactions,
            List<RewardDto> availableRewards,
            List<RewardRedemptionDto> redemptions
    ) {}

    public record PointTransactionDto(
            Long id,
            Long orderId,
            String transactionType,
            int pointsDelta,
            int balanceAfter,
            String description,
            LocalDateTime createdAt
    ) {}

    public record RewardDto(
            Long id,
            String code,
            String name,
            String description,
            int pointsRequired,
            String rewardType,
            BigDecimal rewardValue,
            boolean active
    ) {}

    public record RewardRedemptionDto(
            Long id,
            Long rewardId,
            String rewardName,
            int pointsSpent,
            String voucherCode,
            String status,
            LocalDateTime redeemedAt
    ) {}

    // --- KAMPANYA ---
    public record CampaignDto(
            Long id,
            String code,
            String name,
            String description,
            CampaignType campaignType,
            BigDecimal discountValue,
            BigDecimal minOrderAmount,
            BigDecimal maxDiscountAmount,
            LocalDateTime startDate,
            LocalDateTime endDate,
            LocalTime happyHourStart,
            LocalTime happyHourEnd,
            String minMembershipLevel,
            Integer usageLimit,
            int usageCount,
            boolean stackable,
            boolean active
    ) {}

    // --- BİLDİRİM & REALTIME ---
    public record NotificationDto(
            Long id,
            String targetRole,
            String category,
            String title,
            String message,
            String referenceType,
            Long referenceId,
            boolean read,
            LocalDateTime createdAt
    ) {}

    public record RealtimeEventDto(
            String eventType,
            String targetRole,
            Long targetUserId,
            String title,
            String message,
            Long referenceId,
            LocalDateTime timestamp
    ) {}
}
