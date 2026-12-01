package com.makerly.dto.order;

import com.makerly.entity.Order;

import java.time.Instant;
import java.util.List;

/**
 * Packing slip view: omits prices and totals when order is marked as a gift.
 */
public record PackingSlipDto(
        String orderNumber,
        String shippingName,
        String shippingAddressLine1,
        String shippingAddressLine2,
        String shippingCity,
        String shippingState,
        String shippingPincode,
        boolean isGift,
        String giftMessage,
        Long subtotalPaise,
        Long shippingPaise,
        Long totalPaise,
        List<PackingSlipItem> items,
        Instant createdAt
) {
    public record PackingSlipItem(
            String productTitle,
            String sellerName,
            int quantity,
            Long unitPricePaise,
            Long lineTotalPaise
    ) {}

    public static PackingSlipDto from(Order o) {
        boolean gift = o.isGift();
        return new PackingSlipDto(
                o.getOrderNumber(),
                o.getShippingName(),
                o.getShippingAddressLine1(),
                o.getShippingAddressLine2(),
                o.getShippingCity(),
                o.getShippingState(),
                o.getShippingPincode(),
                gift,
                gift ? o.getGiftMessage() : null,
                gift ? null : o.getSubtotalPaise(),
                gift ? null : o.getShippingPaise(),
                gift ? null : o.getTotalPaise(),
                o.getItems().stream().map(oi -> new PackingSlipItem(
                        oi.getProductTitleSnapshot(),
                        oi.getSeller().getBusinessName(),
                        oi.getQuantity(),
                        gift ? null : oi.getUnitPricePaise(),
                        gift ? null : oi.getLineTotalPaise()
                )).toList(),
                o.getCreatedAt()
        );
    }
}
