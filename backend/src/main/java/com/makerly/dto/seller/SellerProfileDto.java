package com.makerly.dto.seller;

import com.makerly.entity.SellerProfile;
import com.makerly.entity.SellerStatus;

import java.time.Instant;

public record SellerProfileDto(
        Long id,
        Long userId,
        String ownerName,
        String businessName,
        String city,
        String state,
        String craftType,
        String bio,
        SellerStatus status,
        boolean declarationAccepted,
        boolean verified,
        String rejectionReason,
        Instant createdAt
) {
    public static SellerProfileDto from(SellerProfile sp) {
        return new SellerProfileDto(
                sp.getId(),
                sp.getUser().getId(),
                sp.getUser().getFullName(),
                sp.getBusinessName(),
                sp.getCity(),
                sp.getState(),
                sp.getCraftType(),
                sp.getBio(),
                sp.getStatus(),
                sp.isDeclarationAccepted(),
                sp.isVerified(),
                sp.getRejectionReason(),
                sp.getCreatedAt()
        );
    }
}
