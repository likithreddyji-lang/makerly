package com.makerly.controller;

import com.makerly.dto.order.*;
import com.makerly.security.SecurityUtils;
import com.makerly.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/orders/checkout")
    public ResponseEntity<CheckoutResponse> checkout(@Valid @RequestBody CheckoutRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderService.checkout(SecurityUtils.currentPrincipal().getId(), request));
    }

    @GetMapping("/orders")
    public ResponseEntity<List<OrderDto>> myOrders() {
        return ResponseEntity.ok(orderService.listBuyerOrders(SecurityUtils.currentPrincipal().getId()));
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<OrderDto> getOrder(@PathVariable Long orderId) {
        return ResponseEntity.ok(orderService.getOrder(
                orderId, SecurityUtils.currentPrincipal().getId(), SecurityUtils.isAdmin()));
    }

    @GetMapping("/orders/{orderId}/packing-slip")
    public ResponseEntity<PackingSlipDto> getPackingSlip(@PathVariable Long orderId) {
        return ResponseEntity.ok(orderService.getPackingSlip(
                orderId, SecurityUtils.currentPrincipal().getId(), SecurityUtils.isAdmin()));
    }

    @PatchMapping("/seller/orders/{orderId}/status")
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    public ResponseEntity<OrderDto> updateFulfillmentStatus(@PathVariable Long orderId,
                                                            @Valid @RequestBody OrderStatusUpdateRequest request) {
        return ResponseEntity.ok(orderService.updateOrderStatus(
                orderId, SecurityUtils.currentPrincipal().getId(), SecurityUtils.isAdmin(), request.status()));
    }
}
