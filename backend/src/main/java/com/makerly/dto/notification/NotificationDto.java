package com.makerly.dto.notification;

import com.makerly.entity.Notification;
import com.makerly.entity.NotificationChannel;
import java.time.Instant;
import java.util.List;

public record NotificationDto(
        Long id,
        NotificationChannel channel,
        String title,
        String message,
        boolean read,
        String referenceType,
        Long referenceId,
        Instant createdAt
) {
    public static NotificationDto from(Notification n) {
        return new NotificationDto(
                n.getId(),
                n.getChannel(),
                n.getTitle(),
                n.getMessage(),
                n.isRead(),
                n.getReferenceType(),
                n.getReferenceId(),
                n.getCreatedAt()
        );
    }

    public record NotificationListResponse(
            long unreadCount,
            List<NotificationDto> items
    ) {}
}
