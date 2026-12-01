package com.makerly.dto.order;

public record CheckoutResponse(
        OrderDto order,
        String razorpayKeyId,
        String razorpayOrderId,
        long amountPaise,
        String currency
) {}
