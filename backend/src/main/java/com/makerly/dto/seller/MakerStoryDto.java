package com.makerly.dto.seller;

import com.makerly.entity.MakerStory;
import com.makerly.entity.SellerProfile;

import java.time.Instant;

public record MakerStoryDto(
        Long sellerId,
        String businessName,
        boolean verified,
        String city,
        String state,
        String craftType,
        String photoUrl,
        String place,
        String story,
        String howMade,
        Instant updatedAt
) {
    public static MakerStoryDto from(SellerProfile sp, MakerStory ms) {
        return new MakerStoryDto(
                sp.getId(),
                sp.getBusinessName(),
                sp.isVerified(),
                sp.getCity(),
                sp.getState(),
                sp.getCraftType(),
                ms != null ? ms.getPhotoUrl() : null,
                ms != null ? ms.getPlace() : sp.getCity() + ", " + sp.getState(),
                ms != null ? ms.getStory() : null,
                ms != null ? ms.getHowMade() : null,
                ms != null ? ms.getUpdatedAt() : sp.getUpdatedAt()
        );
    }
}
