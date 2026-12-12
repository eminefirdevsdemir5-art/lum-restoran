package com.lume.common.dto;

import com.lume.common.enums.DomainEnums.*;
import com.lume.common.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class OrderDtos {
    private OrderDtos() {}

    public record CreateOrderItemRequest(
            Long productId,
            Long comboMenuId,
            int quantity,
            Long selectedOptionId,
            List<Long> extraIds,
            String itemNote
    ) {}

    public record CreateOrderRequest(
            Long tableId,
            String campaignCode,
            Integer loyaltyPointsToUse,
            String customerNotes,
            List<CreateOrderItemRequest> items
    ) {}

    public record OrderItemExtraDto(Long id, String extraName, BigDecimal extraPrice) {}

    public record OrderItemDto(
            Long id,
            Long productId,
            Long comboMenuId,
            String itemName,
            BigDecimal unitPrice,
            int quantity,
            String selectedOptionName,
            BigDecimal selectedOptionPrice,
            BigDecimal extrasTotal,
            BigDecimal lineTotal,
            OrderStatus itemStatus,
            int estimatedMinutes,
            String itemNote,
            String allergenWarning,
            boolean alreadyReviewed,
            List<OrderItemExtraDto> extras
    ) {}

    public record OrderStatusHistoryDto(
            OrderStatus status,
            String statusLabel,
            String changedBy,
            String note,
            LocalDateTime changedAt
    ) {}

    public record OrderDto(
            Long id,
            String orderNumber,
            Long tableId,
            String tableCode,
            String sectionName,
            Long customerId,
            String customerName,
            Long waiterId,
            String waiterName,
            OrderStatus status,
            String statusLabel,
            BigDecimal subtotal,
            BigDecimal campaignDiscount,
            BigDecimal loyaltyDiscount,
            BigDecimal totalAmount,
            BigDecimal paidAmount,
            BigDecimal remainingAmount,
            String campaignCodeUsed,
            int loyaltyPointsUsed,
            int estimatedPrepMinutes,
            long elapsedMinutes,
            long remainingEstimatedMinutes,
            boolean delayed,
            String customerNotes,
            LocalDateTime orderedAt,
            LocalDateTime deliveredAt,
            List<OrderItemDto> items,
            List<OrderStatusHistoryDto> statusHistory
    ) {}

    public record UpdateOrderStatusRequest(OrderStatus status, Integer estimatedPrepMinutes, String note) {}

    public record PaymentRequest(
            Long orderId,
            String idempotencyKey,
            PaymentMethod paymentMethod,
            SplitMode splitMode,
            Integer splitParts,
            BigDecimal amount,
            BigDecimal extraDiscount,
            Integer loyaltyPointsToRedeem,
            List<Long> orderItemIds,
            String payerLabel,
            String receiptNotes
    ) {}

    public record PaymentDto(
            Long id,
            String paymentNumber,
            Long orderId,
            String orderNumber,
            String tableCode,
            PaymentMethod paymentMethod,
            SplitMode splitMode,
            int splitParts,
            BigDecimal amount,
            BigDecimal discountApplied,
            int loyaltyPointsRedeemed,
            String status,
            boolean simulation,
            String receiptNotes,
            LocalDateTime paidAt
    ) {}

    public record WaiterCallRequest(Long tableId, WaiterCallType callType, String message) {}

    public record WaiterCallDto(
            Long id,
            Long tableId,
            String tableCode,
            String sectionName,
            Long customerId,
            String customerName,
            Long waiterId,
            String waiterName,
            WaiterCallType callType,
            String message,
            WaiterCallStatus status,
            LocalDateTime createdAt,
            LocalDateTime acceptedAt,
            LocalDateTime resolvedAt
    ) {}
}
