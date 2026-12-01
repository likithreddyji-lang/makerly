package com.makerly.controller;

import com.makerly.dto.order.OrderDto;
import com.makerly.dto.order.PaymentVerifyRequest;
import com.makerly.security.SecurityUtils;
import com.makerly.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final OrderService orderService;

    public PaymentController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/verify")
    public ResponseEntity<OrderDto> verifyPayment(@Valid @RequestBody PaymentVerifyRequest request) {
        return ResponseEntity.ok(orderService.verifyPayment(SecurityUtils.currentPrincipal().getId(), request));
    }

    @PostMapping("/webhook")
    public ResponseEntity<Map<String, String>> webhook(
            @RequestBody String rawBody,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        orderService.handleWebhook(rawBody, signature);
        return ResponseEntity.ok(Map.of("status", "ok"));
    }
}
