package com.lume.backend.controller;

import com.lume.backend.repository.CustomerRepository;
import com.lume.backend.security.SecurityUtils;
import com.lume.backend.service.OrderAndPaymentService;
import com.lume.common.dto.ApiResponse;
import com.lume.common.dto.ManagementDtos.KitchenStatsDto;
import com.lume.common.dto.OrderDtos.*;
import com.lume.common.enums.OrderStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class OrderAndPaymentController {

    private final OrderAndPaymentService orderService;
    private final CustomerRepository customerRepository;

    public OrderAndPaymentController(OrderAndPaymentService orderService, CustomerRepository customerRepository) {
        this.orderService = orderService;
        this.customerRepository = customerRepository;
    }

    @PostMapping("/orders")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'WAITER', 'ADMIN')")
    public ApiResponse<OrderDto> createOrder(@RequestBody CreateOrderRequest req) {
        var u = SecurityUtils.currentUser();
        return ApiResponse.ok("Siparişiniz mutfağa iletildi",
                orderService.createOrder(req, u.getUserId(), u.getPrimaryRole()));
    }

    @GetMapping("/orders/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<List<OrderDto>> myOrders() {
        Long cid = customerRepository.findByUserId(SecurityUtils.currentUser().getUserId())
                .map(c -> c.getId()).orElseThrow();
        return ApiResponse.ok(orderService.listCustomerOrders(cid));
    }

    @GetMapping("/orders/{id}")
    public ApiResponse<OrderDto> orderDetail(@PathVariable Long id) {
        var u = SecurityUtils.currentUser();
        return ApiResponse.ok(orderService.getOrder(id, u.getUserId(), u.getPrimaryRole()));
    }

    @GetMapping("/orders")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER')")
    public ApiResponse<List<OrderDto>> allOrders() {
        return ApiResponse.ok(orderService.listAllActiveAndRecentOrders());
    }

    @GetMapping("/tables/{tableId}/orders")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAITER', 'CUSTOMER')")
    public ApiResponse<List<OrderDto>> tableOrders(@PathVariable Long tableId) {
        return ApiResponse.ok(orderService.listTableOrders(tableId));
    }

    @GetMapping("/kitchen/orders")
    @PreAuthorize("hasAnyRole('KITCHEN', 'ADMIN')")
    public ApiResponse<List<OrderDto>> kitchenOrders() {
        return ApiResponse.ok(orderService.listKitchenOrders());
    }

    @GetMapping("/kitchen/stats")
    @PreAuthorize("hasAnyRole('KITCHEN', 'ADMIN')")
    public ApiResponse<KitchenStatsDto> kitchenStats() {
        return ApiResponse.ok(orderService.getKitchenStats());
    }

    @PutMapping("/orders/{id}/status")
    @PreAuthorize("hasAnyRole('KITCHEN', 'WAITER', 'ADMIN')")
    public ApiResponse<OrderDto> updateStatus(@PathVariable Long id, @RequestBody UpdateOrderStatusRequest req) {
        return ApiResponse.ok("Sipariş durumu güncellendi",
                orderService.updateOrderStatus(id, req, SecurityUtils.currentUser().getUsername()));
    }

    @PutMapping("/order-items/{itemId}/status")
    @PreAuthorize("hasAnyRole('KITCHEN', 'ADMIN')")
    public ApiResponse<OrderDto> updateItemStatus(
            @PathVariable Long itemId,
            @RequestParam OrderStatus status,
            @RequestParam(required = false) Integer estimatedMinutes
    ) {
        return ApiResponse.ok("Ürün durumu güncellendi",
                orderService.updateOrderItemStatus(itemId, status, estimatedMinutes, SecurityUtils.currentUser().getUsername()));
    }

    // --- ÖDEMELER ---
    @PostMapping("/payments")
    @PreAuthorize("hasAnyRole('WAITER', 'ADMIN')")
    public ApiResponse<PaymentDto> recordPayment(@RequestBody PaymentRequest req) {
        return ApiResponse.ok("Ödeme kaydedildi",
                orderService.recordPayment(req, SecurityUtils.currentUser().getUserId()));
    }

    @GetMapping("/orders/{orderId}/payments")
    @PreAuthorize("hasAnyRole('WAITER', 'ADMIN', 'CUSTOMER')")
    public ApiResponse<List<PaymentDto>> orderPayments(@PathVariable Long orderId) {
        return ApiResponse.ok(orderService.listOrderPayments(orderId));
    }

    // --- GARSON ÇAĞIRMA & HESAP İSTEME ---
    @PostMapping("/waiter-calls")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'WAITER', 'ADMIN')")
    public ApiResponse<WaiterCallDto> createCall(@RequestBody WaiterCallRequest req) {
        return ApiResponse.ok("Çağrınız iletildi",
                orderService.createWaiterCall(req, SecurityUtils.currentUser().getUserId()));
    }

    @GetMapping("/waiter-calls/active")
    @PreAuthorize("hasAnyRole('WAITER', 'ADMIN')")
    public ApiResponse<List<WaiterCallDto>> activeCalls() {
        return ApiResponse.ok(orderService.listActiveWaiterCalls());
    }

    @GetMapping("/waiter-calls/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<List<WaiterCallDto>> myCalls() {
        Long cid = customerRepository.findByUserId(SecurityUtils.currentUser().getUserId()).map(c -> c.getId()).orElseThrow();
        return ApiResponse.ok(orderService.listCustomerWaiterCalls(cid));
    }

    @PutMapping("/waiter-calls/{id}/accept")
    @PreAuthorize("hasAnyRole('WAITER', 'ADMIN')")
    public ApiResponse<WaiterCallDto> acceptCall(@PathVariable Long id) {
        return ApiResponse.ok("Çağrı kabul edildi",
                orderService.acceptWaiterCall(id, SecurityUtils.currentUser().getUserId()));
    }

    @PutMapping("/waiter-calls/{id}/resolve")
    @PreAuthorize("hasAnyRole('WAITER', 'ADMIN')")
    public ApiResponse<WaiterCallDto> resolveCall(@PathVariable Long id) {
        return ApiResponse.ok("Çağrı tamamlandı", orderService.resolveWaiterCall(id));
    }
}
