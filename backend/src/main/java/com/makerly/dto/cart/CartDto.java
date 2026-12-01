package com.makerly.dto.cart;

import java.util.List;

public record CartDto(
        List<CartLineDto> items,
        long subtotalPaise,
        long shippingPaise,
        long totalPaise
) {
    public record CartLineDto(
            Long productId,
            String title,
            String imageUrl,
            String sellerName,
            long unitPricePaise,
            int quantity,
            long lineTotalPaise,
            int availableStock,
            boolean returnable,
            int returnWindowDays,
            String returnConditions
    ) {}
}
