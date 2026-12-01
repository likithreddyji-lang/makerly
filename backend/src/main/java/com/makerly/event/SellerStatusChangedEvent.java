package com.makerly.event;

import com.makerly.entity.SellerStatus;

public record SellerStatusChangedEvent(
        Long userId,
        Long sellerId,
        String businessName,
        SellerStatus newStatus,
        String reason
) {}
