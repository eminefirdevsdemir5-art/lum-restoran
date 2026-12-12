package com.lume.backend.service;

import com.lume.backend.entity.*;
import com.lume.backend.exception.LumeBusinessException;
import com.lume.backend.repository.*;
import com.lume.common.dto.ManagementDtos.KitchenStatsDto;
import com.lume.common.dto.OrderDtos.*;
import com.lume.common.dto.TableDtos.TableOpenRequest;
import com.lume.common.enums.DomainEnums.*;
import com.lume.common.enums.OrderStatus;
import com.lume.common.enums.RoleName;
import com.lume.common.utility.TurkishFormatters;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class OrderAndPaymentService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderItemExtraRepository orderItemExtraRepository;
    private final OrderStatusHistoryRepository statusHistoryRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentAllocationRepository paymentAllocationRepository;
    private final RestaurantTableRepository tableRepository;
    private final TableSessionRepository sessionRepository;
    private final ProductRepository productRepository;
    private final ProductOptionRepository optionRepository;
    private final ProductExtraRepository extraRepository;
    private final ComboMenuRepository comboMenuRepository;
    private final CustomerRepository customerRepository;
    private final EmployeeRepository employeeRepository;
    private final WaiterCallRepository waiterCallRepository;
    private final ProductReviewRepository productReviewRepository;
    private final InventoryService inventoryService;
    private final CampaignAndLoyaltyService campaignAndLoyaltyService;
    private final TableAndQrService tableAndQrService;
    private final AuditAndNotificationService notificationService;

    public OrderAndPaymentService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            OrderItemExtraRepository orderItemExtraRepository,
            OrderStatusHistoryRepository statusHistoryRepository,
            PaymentRepository paymentRepository,
            PaymentAllocationRepository paymentAllocationRepository,
            RestaurantTableRepository tableRepository,
            TableSessionRepository sessionRepository,
            ProductRepository productRepository,
            ProductOptionRepository optionRepository,
            ProductExtraRepository extraRepository,
            ComboMenuRepository comboMenuRepository,
            CustomerRepository customerRepository,
            EmployeeRepository employeeRepository,
            WaiterCallRepository waiterCallRepository,
            ProductReviewRepository productReviewRepository,
            InventoryService inventoryService,
            CampaignAndLoyaltyService campaignAndLoyaltyService,
            TableAndQrService tableAndQrService,
            AuditAndNotificationService notificationService
    ) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.orderItemExtraRepository = orderItemExtraRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.paymentRepository = paymentRepository;
        this.paymentAllocationRepository = paymentAllocationRepository;
        this.tableRepository = tableRepository;
        this.sessionRepository = sessionRepository;
        this.productRepository = productRepository;
        this.optionRepository = optionRepository;
        this.extraRepository = extraRepository;
        this.comboMenuRepository = comboMenuRepository;
        this.customerRepository = customerRepository;
        this.employeeRepository = employeeRepository;
        this.waiterCallRepository = waiterCallRepository;
        this.productReviewRepository = productReviewRepository;
        this.inventoryService = inventoryService;
        this.campaignAndLoyaltyService = campaignAndLoyaltyService;
        this.tableAndQrService = tableAndQrService;
        this.notificationService = notificationService;
    }

    /**
     * Backend fiyat doğrulamalı BigDecimal sipariş oluşturma.
     */
    @Transactional
    public OrderDto createOrder(CreateOrderRequest req, Long actingUserId, RoleName actingRole) {
        if (req.items() == null || req.items().isEmpty()) {
            throw new LumeBusinessException("Sepetiniz boş. Sipariş vermek için en az bir ürün seçin.");
        }
        RestaurantTable table = tableRepository.findById(req.tableId())
                .orElseThrow(() -> new LumeBusinessException("Seçilen masa bulunamadı."));

        Customer customer = actingRole == RoleName.CUSTOMER
                ? customerRepository.findByUserId(actingUserId).orElse(null) : null;
        Employee waiter = actingRole == RoleName.WAITER
                ? employeeRepository.findByUserId(actingUserId).orElse(table.getAssignedWaiter())
                : table.getAssignedWaiter();

        TableSession session = sessionRepository.findFirstByTableIdAndStatusOrderByOpenedAtDesc(table.getId(), "OPEN")
                .orElseGet(() -> {
                    tableAndQrService.openTable(table.getId(), new TableOpenRequest(
                            Math.min(2, table.getCapacity()),
                            customer != null ? customer.getId() : null,
                            waiter != null ? waiter.getId() : null,
                            "Sipariş ile otomatik açıldı"
                    ));
                    return sessionRepository.findFirstByTableIdAndStatusOrderByOpenedAtDesc(table.getId(), "OPEN").orElseThrow();
                });

        Order order = new Order();
        order.setOrderNumber("LM-" + LocalDate.now().toString().replace("-", "").substring(2) + "-"
                + String.format("%04d", (int) (Math.random() * 9000 + 1000)));
        order.setTable(table);
        order.setTableSession(session);
        order.setCustomer(customer != null ? customer : session.getCustomer());
        order.setWaiter(waiter != null ? waiter : session.getWaiter());
        order.setStatus(OrderStatus.RECEIVED);
        order.setCustomerNotes(req.customerNotes());
        order.setOrderedAt(LocalDateTime.now());
        order = orderRepository.save(order);

        BigDecimal subtotal = BigDecimal.ZERO;
        int maxPrep = 10;

        for (CreateOrderItemRequest itemReq : req.items()) {
            int qty = Math.max(1, itemReq.quantity());
            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setQuantity(qty);
            oi.setItemNote(itemReq.itemNote());
            oi.setItemStatus(OrderStatus.RECEIVED);

            BigDecimal unitPrice;
            BigDecimal optionPrice = BigDecimal.ZERO;
            BigDecimal extrasPerUnit = BigDecimal.ZERO;
            List<ProductExtra> chosenExtras = List.of();

            if (itemReq.productId() != null) {
                Product prod = productRepository.findById(itemReq.productId())
                        .orElseThrow(() -> new LumeBusinessException("Ürün bulunamadı: " + itemReq.productId()));
                if (!prod.isAvailable() || !inventoryService.hasEnoughStockForProduct(prod.getId(), qty)) {
                    throw new LumeBusinessException(prod.getName() + " şu anda stok yetersizliği nedeniyle satışa kapalıdır.");
                }
                oi.setProduct(prod);
                oi.setItemNameSnapshot(prod.getName());
                unitPrice = TurkishFormatters.scale(prod.getPrice());
                oi.setEstimatedMinutes(prod.getPrepTimeMinutes());
                maxPrep = Math.max(maxPrep, prod.getPrepTimeMinutes());

                if (!prod.getAllergens().isEmpty()) {
                    oi.setAllergenWarning(prod.getAllergens().stream().map(Allergen::getName).sorted().collect(Collectors.joining(", ")));
                }
                if (itemReq.selectedOptionId() != null) {
                    ProductOption opt = optionRepository.findById(itemReq.selectedOptionId()).orElse(null);
                    if (opt != null && opt.getProduct().getId().equals(prod.getId())) {
                        oi.setSelectedOptionName(opt.getName());
                        optionPrice = TurkishFormatters.scale(opt.getAdditionalPrice());
                    }
                }
                if (itemReq.extraIds() != null && !itemReq.extraIds().isEmpty()) {
                    chosenExtras = extraRepository.findByIdIn(itemReq.extraIds());
                    for (ProductExtra ex : chosenExtras) {
                        extrasPerUnit = extrasPerUnit.add(TurkishFormatters.scale(ex.getPrice()));
                    }
                }
            } else if (itemReq.comboMenuId() != null) {
                ComboMenu cm = comboMenuRepository.findById(itemReq.comboMenuId())
                        .orElseThrow(() -> new LumeBusinessException("Kombinasyon menü bulunamadı."));
                if (!cm.isAvailable() || !inventoryService.hasEnoughStockForCombo(cm.getId(), qty)) {
                    throw new LumeBusinessException(cm.getName() + " bileşenlerinden birinde stok yetersiz.");
                }
                oi.setComboMenu(cm);
                oi.setItemNameSnapshot(cm.getName() + " (Özel Menü)");
                unitPrice = TurkishFormatters.scale(cm.getPrice());
                oi.setEstimatedMinutes(cm.getPrepTimeMinutes());
                maxPrep = Math.max(maxPrep, cm.getPrepTimeMinutes());
            } else {
                throw new LumeBusinessException("Sipariş kaleminde ürün veya özel menü belirtilmelidir.");
            }

            oi.setUnitPrice(unitPrice);
            oi.setSelectedOptionPrice(optionPrice);
            oi.setExtrasTotal(extrasPerUnit);
            BigDecimal lineTotal = unitPrice.add(optionPrice).add(extrasPerUnit).multiply(BigDecimal.valueOf(qty));
            oi.setLineTotal(TurkishFormatters.scale(lineTotal));
            oi = orderItemRepository.save(oi);

            for (ProductExtra ex : chosenExtras) {
                OrderItemExtra oie = new OrderItemExtra();
                oie.setOrderItem(oi);
                oie.setProductExtra(ex);
                oie.setExtraNameSnapshot(ex.getName());
                oie.setExtraPrice(TurkishFormatters.scale(ex.getPrice()));
                orderItemExtraRepository.save(oie);
            }
            subtotal = subtotal.add(oi.getLineTotal());
        }

        // Kampanya ve sadakat indirimi (backend doğrulamalı)
        var campRes = campaignAndLoyaltyService.evaluateCampaign(req.campaignCode(), order.getCustomer(), subtotal);
        BigDecimal campaignDisc = campRes.discountAmount();
        BigDecimal afterCamp = TurkishFormatters.nonNegative(subtotal.subtract(campaignDisc));

        BigDecimal loyaltyDisc = BigDecimal.ZERO;
        int pointsUsed = req.loyaltyPointsToUse() != null ? Math.max(0, req.loyaltyPointsToUse()) : 0;
        if (pointsUsed > 0 && order.getCustomer() != null) {
            if (campRes.campaign() != null && !campRes.campaign().isStackable()) {
                throw new LumeBusinessException("Seçilen kampanya sadakat puanı indirimi ile birlikte kullanılamaz.");
            }
            loyaltyDisc = campaignAndLoyaltyService.redeemPointsForDiscount(order.getCustomer(), order, pointsUsed).min(afterCamp);
        }

        order.setSubtotal(TurkishFormatters.scale(subtotal));
        order.setCampaign(campRes.campaign());
        order.setCampaignCodeUsed(campRes.campaign() != null ? campRes.campaign().getCode() : null);
        order.setCampaignDiscount(campaignDisc);
        order.setLoyaltyPointsUsed(pointsUsed);
        order.setLoyaltyDiscount(loyaltyDisc);
        order.setTotalAmount(TurkishFormatters.nonNegative(afterCamp.subtract(loyaltyDisc)));
        order.setEstimatedPrepMinutes(maxPrep);
        order = orderRepository.save(order);

        if (campRes.campaign() != null) {
            campaignAndLoyaltyService.recordCampaignUsage(campRes.campaign(), order.getCustomer(), order, campaignDisc);
        }

        addStatusHistory(order, OrderStatus.RECEIVED, actingRole.name(), "Sipariş oluşturuldu");

        notificationService.notifyRole("KITCHEN", "ORDER_CREATED",
                "Yeni Sipariş: " + order.getOrderNumber(),
                table.getSection().getName() + " / Masa " + table.getTableCode() + " için yeni sipariş geldi.",
                "ORDER", order.getId());
        notificationService.notifyRole("WAITER", "ORDER_CREATED",
                "Yeni Sipariş: Masa " + table.getTableCode(),
                order.getOrderNumber() + " numaralı sipariş mutfağa iletildi.",
                "ORDER", order.getId());
        notificationService.audit("ORDER_CREATED", "ORDER", String.valueOf(order.getId()),
                "Sipariş: " + order.getOrderNumber() + " Tutar: " + order.getTotalAmount());

        return toOrderDto(order);
    }

    /**
     * Sipariş durumunu günceller. Mutfak CONFIRMED yaptığında stok otomatik düşülür.
     */
    @Transactional
    public OrderDto updateOrderStatus(Long orderId, UpdateOrderStatusRequest req, String actorName) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new LumeBusinessException("Sipariş bulunamadı."));
        OrderStatus next = req.status();
        if (next == null) {
            throw new LumeBusinessException("Yeni durum belirtilmelidir.");
        }
        if (req.estimatedPrepMinutes() != null && req.estimatedPrepMinutes() > 0) {
            order.setEstimatedPrepMinutes(req.estimatedPrepMinutes());
        }

        List<OrderItem> items = orderItemRepository.findByOrderIdOrderByIdAsc(orderId);
        Map<Long, List<OrderItemExtra>> extrasMap = loadExtrasMap(items);

        LocalDateTime now = LocalDateTime.now();
        switch (next) {
            case CONFIRMED -> {
                if (!order.isStockDeducted()) {
                    inventoryService.deductForOrder(order, items, extrasMap, actorName);
                    order.setStockDeducted(true);
                }
                order.setConfirmedAt(now);
            }
            case PREPARING -> {
                if (!order.isStockDeducted()) {
                    inventoryService.deductForOrder(order, items, extrasMap, actorName);
                    order.setStockDeducted(true);
                    order.setConfirmedAt(now);
                }
                order.setPreparingAt(now);
            }
            case READY -> order.setReadyAt(now);
            case PICKED_UP -> order.setPickedUpAt(now);
            case DELIVERED -> {
                order.setDeliveredAt(now);
                for (OrderItem oi : items) {
                    if (oi.getProduct() != null) {
                        Product p = oi.getProduct();
                        p.setTotalSold(p.getTotalSold() + oi.getQuantity());
                        productRepository.save(p);
                    }
                }
            }
            case CANCELLED -> {
                if (order.getStatus() == OrderStatus.DELIVERED) {
                    throw new LumeBusinessException("Teslim edilmiş sipariş iptal edilemez.");
                }
                if (order.isStockDeducted() && order.getStatus().getStageIndex() <= OrderStatus.CONFIRMED.getStageIndex()) {
                    inventoryService.restoreForCancelledOrder(order, items, extrasMap, actorName);
                    order.setStockDeducted(false);
                }
                campaignAndLoyaltyService.reversePointsOnOrderCancel(order);
                order.setCancelledAt(now);
            }
            default -> {}
        }

        order.setStatus(next);
        orderRepository.save(order);

        for (OrderItem oi : items) {
            oi.setItemStatus(next);
        }
        orderItemRepository.saveAll(items);
        addStatusHistory(order, next, actorName, req.note() != null ? req.note() : next.getTurkishLabel());

        // Gerçek zamanlı rol bildirimleri
        if (order.getCustomer() != null) {
            notificationService.notifyUser(order.getCustomer().getUser(), "ORDER_STATUS_CHANGED",
                    "Sipariş Durumu: " + next.getTurkishLabel(),
                    order.getOrderNumber() + " numaralı siparişiniz: " + next.getTurkishLabel(),
                    "ORDER", order.getId());
        }
        if (next == OrderStatus.READY) {
            notificationService.notifyRole("WAITER", "ORDER_READY",
                    "Yemek Servise Hazır! Masa " + order.getTable().getTableCode(),
                    order.getOrderNumber() + " (" + order.getTable().getSection().getName() + ") teslim alınmayı bekliyor.",
                    "ORDER", order.getId());
        }
        notificationService.broadcastRefresh("ORDER_STATUS_CHANGED", "ALL", null,
                "Sipariş Güncellendi", order.getOrderNumber() + " -> " + next.getTurkishLabel(), order.getId());
        return toOrderDto(order);
    }

    @Transactional
    public OrderDto updateOrderItemStatus(Long orderItemId, OrderStatus status, Integer estimatedMinutes, String actorName) {
        OrderItem oi = orderItemRepository.findById(orderItemId)
                .orElseThrow(() -> new LumeBusinessException("Sipariş kalemi bulunamadı."));
        oi.setItemStatus(status);
        if (estimatedMinutes != null && estimatedMinutes > 0) {
            oi.setEstimatedMinutes(estimatedMinutes);
        }
        orderItemRepository.save(oi);
        notificationService.broadcastRefresh("ORDER_STATUS_CHANGED", "ALL", null,
                "Ürün Durumu Güncellendi", oi.getItemNameSnapshot() + " -> " + status.getTurkishLabel(), oi.getOrder().getId());
        return toOrderDto(oi.getOrder());
    }

    /**
     * Ödeme kaydı ve simülasyonu (çift ödeme engelli, kişi/ürün bazlı bölüştürme & kısmi ödeme destekli).
     */
    @Transactional
    public PaymentDto recordPayment(PaymentRequest req, Long actorUserId) {
        String idemp = (req.idempotencyKey() != null && !req.idempotencyKey().isBlank())
                ? req.idempotencyKey().trim()
                : "PAY-" + req.orderId() + "-" + System.currentTimeMillis();
        if (paymentRepository.findByIdempotencyKey(idemp).isPresent()) {
            throw new LumeBusinessException("Bu ödeme işlemi zaten kaydedilmiş (çift ödeme engellendi).", HttpStatus.CONFLICT);
        }

        Order order = orderRepository.findById(req.orderId())
                .orElseThrow(() -> new LumeBusinessException("Sipariş bulunamadı."));
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new LumeBusinessException("İptal edilmiş siparişe ödeme kaydedilemez.");
        }

        BigDecimal remaining = order.getRemainingAmount();
        if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
            throw new LumeBusinessException("Bu siparişin hesabı zaten tamamen ödenmiştir.");
        }

        BigDecimal extraDiscount = TurkishFormatters.nonNegative(req.extraDiscount());
        int extraLoyaltyPoints = req.loyaltyPointsToRedeem() != null ? Math.max(0, req.loyaltyPointsToRedeem()) : 0;
        if (extraLoyaltyPoints > 0 && order.getCustomer() != null) {
            BigDecimal loyaltyDisc = campaignAndLoyaltyService.redeemPointsForDiscount(order.getCustomer(), order, extraLoyaltyPoints);
            extraDiscount = extraDiscount.add(loyaltyDisc);
            order.setLoyaltyPointsUsed(order.getLoyaltyPointsUsed() + extraLoyaltyPoints);
            order.setLoyaltyDiscount(order.getLoyaltyDiscount().add(loyaltyDisc));
        }

        if (extraDiscount.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal newTotal = TurkishFormatters.nonNegative(order.getTotalAmount().subtract(extraDiscount));
            order.setTotalAmount(newTotal);
            remaining = order.getRemainingAmount();
        }

        BigDecimal payAmount = req.amount() != null && req.amount().compareTo(BigDecimal.ZERO) > 0
                ? TurkishFormatters.scale(req.amount()) : remaining;
        if (payAmount.compareTo(remaining) > 0) {
            payAmount = remaining;
        }
        if (payAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new LumeBusinessException("Ödenecek tutar sıfırdan büyük olmalıdır.");
        }

        Payment payment = new Payment();
        payment.setPaymentNumber("ODM-" + LocalDate.now().toString().replace("-", "").substring(2) + "-"
                + String.format("%04d", (int) (Math.random() * 9000 + 1000)));
        payment.setIdempotencyKey(idemp);
        payment.setOrder(order);
        payment.setProcessedByUserId(actorUserId);
        payment.setPaymentMethod(req.paymentMethod() != null ? req.paymentMethod() : PaymentMethod.CARD);
        payment.setSplitMode(req.splitMode() != null ? req.splitMode() : SplitMode.FULL);
        payment.setSplitParts(req.splitParts() != null && req.splitParts() > 0 ? req.splitParts() : 1);
        payment.setAmount(payAmount);
        payment.setDiscountApplied(extraDiscount);
        payment.setLoyaltyPointsRedeemed(extraLoyaltyPoints);
        payment.setStatus("COMPLETED");
        payment.setSimulation(true);
        payment.setReceiptNotes(req.receiptNotes());
        payment.setPaidAt(LocalDateTime.now());
        final Payment savedPayment = paymentRepository.save(payment);

        if (req.orderItemIds() != null && !req.orderItemIds().isEmpty()) {
            for (Long itemId : req.orderItemIds()) {
                orderItemRepository.findById(itemId).ifPresent(oi -> {
                    PaymentAllocation pa = new PaymentAllocation();
                    pa.setPayment(savedPayment);
                    pa.setOrderItem(oi);
                    pa.setPayerLabel(req.payerLabel() != null ? req.payerLabel() : "Misafir");
                    pa.setAllocatedAmount(oi.getLineTotal());
                    paymentAllocationRepository.save(pa);
                });
            }
        } else {
            PaymentAllocation pa = new PaymentAllocation();
            pa.setPayment(savedPayment);
            pa.setPayerLabel(req.payerLabel() != null ? req.payerLabel() : "Genel Hesap");
            pa.setAllocatedAmount(payAmount);
            paymentAllocationRepository.save(pa);
        }

        order.setPaidAmount(TurkishFormatters.scale(order.getPaidAmount().add(payAmount)));
        if (order.getRemainingAmount().compareTo(BigDecimal.ZERO) == 0) {
            int earned = campaignAndLoyaltyService.awardPointsForPaidOrder(order);
            if (earned > 0) {
                order.setLoyaltyAwarded(true);
            }
        }
        orderRepository.save(order);

        notificationService.broadcastRefresh("PAYMENT_COMPLETED", "ALL", null,
                "Ödeme Alındı",
                order.getOrderNumber() + " için " + TurkishFormatters.formatCurrency(payAmount) + " ödeme kaydedildi.",
                order.getId());
        notificationService.audit("PAYMENT_RECORDED", "PAYMENT", String.valueOf(savedPayment.getId()),
                savedPayment.getPaymentNumber() + " - " + payAmount + " TL (" + savedPayment.getPaymentMethod() + ")");

        return toPaymentDto(savedPayment);
    }

    // --- GARSON ÇAĞIRMA & HESAP İSTEME ---
    @Transactional
    public WaiterCallDto createWaiterCall(WaiterCallRequest req, Long actingUserId) {
        RestaurantTable table = tableRepository.findById(req.tableId())
                .orElseThrow(() -> new LumeBusinessException("Masa bulunamadı."));
        Customer customer = customerRepository.findByUserId(actingUserId).orElse(null);
        TableSession session = sessionRepository.findFirstByTableIdAndStatusOrderByOpenedAtDesc(table.getId(), "OPEN").orElse(null);

        WaiterCall call = new WaiterCall();
        call.setTable(table);
        call.setTableSession(session);
        call.setCustomer(customer);
        call.setWaiter(table.getAssignedWaiter());
        call.setCallType(req.callType() != null ? req.callType() : WaiterCallType.WAITER);
        call.setMessage(req.message() != null && !req.message().isBlank()
                ? req.message()
                : (call.getCallType() == WaiterCallType.BILL ? "Hesap isteniyor" : "Garson masaya çağrıldı"));
        call.setStatus(WaiterCallStatus.PENDING);
        call = waiterCallRepository.save(call);

        String title = call.getCallType() == WaiterCallType.BILL
                ? "Hesap İstendi! Masa " + table.getTableCode()
                : "Garson Çağrıldı! Masa " + table.getTableCode();
        notificationService.notifyRole("WAITER", "WAITER_CALL", title,
                table.getSection().getName() + " / Masa " + table.getTableCode() + ": " + call.getMessage(),
                "WAITER_CALL", call.getId());
        return toWaiterCallDto(call);
    }

    @Transactional
    public WaiterCallDto acceptWaiterCall(Long callId, Long waiterUserId) {
        WaiterCall call = waiterCallRepository.findById(callId)
                .orElseThrow(() -> new LumeBusinessException("Çağrı bulunamadı."));
        Employee waiter = employeeRepository.findByUserId(waiterUserId).orElse(null);
        call.setWaiter(waiter);
        call.setStatus(WaiterCallStatus.ACCEPTED);
        call.setAcceptedAt(LocalDateTime.now());
        call = waiterCallRepository.save(call);

        if (call.getCustomer() != null) {
            String wName = waiter != null ? waiter.getUser().getFullName() : "Garsonunuz";
            notificationService.notifyUser(call.getCustomer().getUser(), "WAITER_CALL_ACCEPTED",
                    "Garsonunuz Yolda!",
                    wName + " çağrınızı kabul etti, " + call.getTable().getTableCode() + " masasına geliyor.",
                    "WAITER_CALL", call.getId());
        }
        return toWaiterCallDto(call);
    }

    @Transactional
    public WaiterCallDto resolveWaiterCall(Long callId) {
        WaiterCall call = waiterCallRepository.findById(callId)
                .orElseThrow(() -> new LumeBusinessException("Çağrı bulunamadı."));
        call.setStatus(WaiterCallStatus.RESOLVED);
        call.setResolvedAt(LocalDateTime.now());
        return toWaiterCallDto(waiterCallRepository.save(call));
    }

    public List<WaiterCallDto> listActiveWaiterCalls() {
        return waiterCallRepository.findByStatusInOrderByCreatedAtDesc(
                List.of(WaiterCallStatus.PENDING, WaiterCallStatus.ACCEPTED)
        ).stream().map(this::toWaiterCallDto).toList();
    }

    public List<WaiterCallDto> listCustomerWaiterCalls(Long customerId) {
        return waiterCallRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(this::toWaiterCallDto).toList();
    }

    // --- SORGULAR ---
    public List<OrderDto> listCustomerOrders(Long customerId) {
        return orderRepository.findByCustomerIdOrderByOrderedAtDesc(customerId).stream()
                .map(this::toOrderDto).toList();
    }

    public List<OrderDto> listKitchenOrders() {
        List<Order> active = orderRepository.findByStatusInOrderByOrderedAtAsc(
                List.of(OrderStatus.RECEIVED, OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY)
        );
        LocalDateTime startToday = LocalDate.now().atStartOfDay();
        List<Order> todayDone = orderRepository.findByOrderedAtBetweenOrderByOrderedAtDesc(startToday, LocalDateTime.now())
                .stream().filter(o -> o.getStatus() == OrderStatus.PICKED_UP || o.getStatus() == OrderStatus.DELIVERED)
                .limit(25).toList();
        List<Order> merged = new ArrayList<>(active);
        merged.addAll(todayDone);
        return merged.stream().map(this::toOrderDto).toList();
    }

    public KitchenStatsDto getKitchenStats() {
        LocalDateTime startToday = LocalDate.now().atStartOfDay();
        List<Order> today = orderRepository.findByOrderedAtBetweenOrderByOrderedAtDesc(startToday, LocalDateTime.now());
        List<Order> completed = today.stream()
                .filter(o -> o.getReadyAt() != null && o.getOrderedAt() != null).toList();
        double avgPrep = completed.isEmpty() ? 0.0
                : completed.stream().mapToLong(o -> Math.max(1, Duration.between(o.getOrderedAt(), o.getReadyAt()).toMinutes()))
                .average().orElse(0.0);

        List<Order> active = orderRepository.findByStatusInOrderByOrderedAtAsc(
                List.of(OrderStatus.RECEIVED, OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY));
        long newCnt = active.stream().filter(o -> o.getStatus() == OrderStatus.RECEIVED || o.getStatus() == OrderStatus.CONFIRMED).count();
        long prepCnt = active.stream().filter(o -> o.getStatus() == OrderStatus.PREPARING).count();
        long readyCnt = active.stream().filter(o -> o.getStatus() == OrderStatus.READY).count();
        long delayed = active.stream().filter(o -> o.getStatus() != OrderStatus.READY
                && Duration.between(o.getOrderedAt(), LocalDateTime.now()).toMinutes() > o.getEstimatedPrepMinutes()).count();
        return new KitchenStatsDto(completed.size(), Math.round(avgPrep * 10.0) / 10.0, newCnt, prepCnt, readyCnt, delayed);
    }

    public List<OrderDto> listAllActiveAndRecentOrders() {
        LocalDateTime from = LocalDateTime.now().minusDays(30);
        return orderRepository.findByOrderedAtBetweenOrderByOrderedAtDesc(from, LocalDateTime.now().plusHours(1))
                .stream().limit(150).map(this::toOrderDto).toList();
    }

    public List<OrderDto> listTableOrders(Long tableId) {
        return orderRepository.findByTableIdAndStatusNotInOrderByOrderedAtDesc(tableId, List.of(OrderStatus.CANCELLED))
                .stream().limit(30).map(this::toOrderDto).toList();
    }

    public OrderDto getOrder(Long orderId, Long actingUserId, RoleName role) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new LumeBusinessException("Sipariş bulunamadı."));
        if (role == RoleName.CUSTOMER) {
            Customer c = customerRepository.findByUserId(actingUserId).orElse(null);
            if (c == null || order.getCustomer() == null || !order.getCustomer().getId().equals(c.getId())) {
                throw new LumeBusinessException("Başka bir müşterinin siparişine erişemezsiniz.", HttpStatus.FORBIDDEN);
            }
        }
        return toOrderDto(order);
    }

    public List<PaymentDto> listOrderPayments(Long orderId) {
        return paymentRepository.findByOrderIdOrderByPaidAtDesc(orderId).stream().map(this::toPaymentDto).toList();
    }

    private void addStatusHistory(Order order, OrderStatus status, String by, String note) {
        OrderStatusHistory h = new OrderStatusHistory();
        h.setOrder(order);
        h.setStatus(status);
        h.setChangedBy(by);
        h.setNote(note);
        h.setChangedAt(LocalDateTime.now());
        statusHistoryRepository.save(h);
    }

    private Map<Long, List<OrderItemExtra>> loadExtrasMap(List<OrderItem> items) {
        List<Long> ids = items.stream().map(OrderItem::getId).toList();
        if (ids.isEmpty()) return Map.of();
        return orderItemExtraRepository.findByOrderItemIdIn(ids).stream()
                .collect(Collectors.groupingBy(e -> e.getOrderItem().getId()));
    }

    public OrderDto toOrderDto(Order o) {
        List<OrderItem> items = orderItemRepository.findByOrderIdOrderByIdAsc(o.getId());
        Map<Long, List<OrderItemExtra>> extrasMap = loadExtrasMap(items);
        List<OrderItemDto> itemDtos = items.stream().map(oi -> new OrderItemDto(
                oi.getId(),
                oi.getProduct() != null ? oi.getProduct().getId() : null,
                oi.getComboMenu() != null ? oi.getComboMenu().getId() : null,
                oi.getItemNameSnapshot(), oi.getUnitPrice(), oi.getQuantity(),
                oi.getSelectedOptionName(), oi.getSelectedOptionPrice(), oi.getExtrasTotal(),
                oi.getLineTotal(), oi.getItemStatus(), oi.getEstimatedMinutes(),
                oi.getItemNote(), oi.getAllergenWarning(),
                productReviewRepository.existsByOrderItemId(oi.getId()),
                extrasMap.getOrDefault(oi.getId(), List.of()).stream()
                        .map(ex -> new OrderItemExtraDto(ex.getId(), ex.getExtraNameSnapshot(), ex.getExtraPrice())).toList()
        )).toList();

        List<OrderStatusHistoryDto> hist = statusHistoryRepository.findByOrderIdOrderByChangedAtAsc(o.getId()).stream()
                .map(h -> new OrderStatusHistoryDto(h.getStatus(), h.getStatus().getTurkishLabel(),
                        h.getChangedBy(), h.getNote(), h.getChangedAt()))
                .toList();

        LocalDateTime endRef = o.getDeliveredAt() != null ? o.getDeliveredAt()
                : (o.getCancelledAt() != null ? o.getCancelledAt() : LocalDateTime.now());
        long elapsed = Math.max(0, Duration.between(o.getOrderedAt(), endRef).toMinutes());
        long remEst = o.getStatus().getStageIndex() >= OrderStatus.READY.getStageIndex() || o.getStatus() == OrderStatus.CANCELLED
                ? 0 : Math.max(0, o.getEstimatedPrepMinutes() - elapsed);
        boolean delayed = o.getStatus() != OrderStatus.READY && o.getStatus() != OrderStatus.PICKED_UP
                && o.getStatus() != OrderStatus.DELIVERED && o.getStatus() != OrderStatus.CANCELLED
                && elapsed > o.getEstimatedPrepMinutes();

        return new OrderDto(
                o.getId(), o.getOrderNumber(), o.getTable().getId(), o.getTable().getTableCode(),
                o.getTable().getSection().getName(),
                o.getCustomer() != null ? o.getCustomer().getId() : null,
                o.getCustomer() != null ? o.getCustomer().getUser().getFullName() : "Misafir",
                o.getWaiter() != null ? o.getWaiter().getId() : null,
                o.getWaiter() != null ? o.getWaiter().getUser().getFullName() : "Atanmadı",
                o.getStatus(), o.getStatus().getTurkishLabel(),
                o.getSubtotal(), o.getCampaignDiscount(), o.getLoyaltyDiscount(),
                o.getTotalAmount(), o.getPaidAmount(), o.getRemainingAmount(),
                o.getCampaignCodeUsed(), o.getLoyaltyPointsUsed(),
                o.getEstimatedPrepMinutes(), elapsed, remEst, delayed,
                o.getCustomerNotes(), o.getOrderedAt(), o.getDeliveredAt(),
                itemDtos, hist
        );
    }

    private PaymentDto toPaymentDto(Payment p) {
        return new PaymentDto(
                p.getId(), p.getPaymentNumber(), p.getOrder().getId(), p.getOrder().getOrderNumber(),
                p.getOrder().getTable().getTableCode(), p.getPaymentMethod(), p.getSplitMode(), p.getSplitParts(),
                p.getAmount(), p.getDiscountApplied(), p.getLoyaltyPointsRedeemed(), p.getStatus(),
                p.isSimulation(), p.getReceiptNotes(), p.getPaidAt()
        );
    }

    private WaiterCallDto toWaiterCallDto(WaiterCall wc) {
        return new WaiterCallDto(
                wc.getId(), wc.getTable().getId(), wc.getTable().getTableCode(),
                wc.getTable().getSection().getName(),
                wc.getCustomer() != null ? wc.getCustomer().getId() : null,
                wc.getCustomer() != null ? wc.getCustomer().getUser().getFullName() : "Misafir",
                wc.getWaiter() != null ? wc.getWaiter().getId() : null,
                wc.getWaiter() != null ? wc.getWaiter().getUser().getFullName() : null,
                wc.getCallType(), wc.getMessage(), wc.getStatus(),
                wc.getCreatedAt(), wc.getAcceptedAt(), wc.getResolvedAt()
        );
    }
}
