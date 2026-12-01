package com.makerly.dto.order;

import com.makerly.entity.Order;
import com.makerly.entity.OrderItem;
import com.makerly.entity.OrderStatus;

import java.time.Instant;
import java.util.List;

public record OrderDto(
        Long id,
        String orderNumber,
        OrderStatus status,
        String shippingName,
        String shippingPhone,
        String shippingAddressLine1,
        String shippingAddressLine2,
        String shippingCity,
        String shippingState,
        String shippingPincode,
        boolean isGift,
        String giftMessage,
        long subtotalPaise,
        long shippingPaise,
        long totalPaise,
        List<OrderItemDto> items,
        Instant createdAt
) {
    public record OrderItemDto(
            Long id,
            Long productId,
            Long sellerId,
            String sellerName,
            String productTitle,
            long unitPricePaise,
            int quantity,
            long lineTotalPaise,
            boolean returnable,
            int returnWindowDays,
            String returnConditions
    ) {
        public static OrderItemDto from(OrderItem oi) {
            return new OrderItemDto(
                    oi.getId(),
                    oi.getProduct().getId(),
                    oi.getSeller().getId(),
                    oi.getSeller().getBusinessName(),
                    oi.getProductTitleSnapshot(),
                    oi.getUnitPricePaise(),
                    oi.getQuantity(),
                    oi.getLineTotalPaise(),
                    oi.isReturnableSnapshot(),
                    oi.getReturnWindowDaysSnapshot(),
                    oi.getReturnConditionsSnapshot()
            );
        }
    }

    public static OrderDto from(Order o) {
        return new OrderDto(
                o.getId(),
                o.getOrderNumber(),
                o.getStatus(),
                o.getShippingName(),
                o.getShippingPhone(),
                o.getShippingAddressLine1(),
                o.getShippingAddressLine2(),
                o.getShippingCity(),
                o.getShippingState(),
                o.getShippingPincode(),
                o.isGift(),
                o.getGiftMessage(),
                o.getSubtotalPaise(),
                o.getShippingPaise(),
                o.getTotalPaise(),
                o.getItems().stream().map(OrderItemDto::from).toList(),
                o.getCreatedAt()
        );
    }
}
