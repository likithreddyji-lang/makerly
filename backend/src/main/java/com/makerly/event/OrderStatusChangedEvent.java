package com.makerly.event;

import com.makerly.entity.OrderStatus;

public record OrderStatusChangedEvent(
        Long buyerId,
        Long orderId,
        String orderNumber,
        OrderStatus newStatus
) {}
