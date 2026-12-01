package com.makerly.service.notification;

import com.makerly.entity.*;
import com.makerly.repository.NotificationRepository;
import org.springframework.stereotype.Component;

@Component
public class InAppNotificationSender implements NotificationSender {

    private final NotificationRepository notificationRepo;

    public InAppNotificationSender(NotificationRepository notificationRepo) {
        this.notificationRepo = notificationRepo;
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.IN_APP;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public void send(User user, String title, String message, String referenceType, Long referenceId) {
        Notification n = new Notification();
        n.setUser(user);
        n.setChannel(NotificationChannel.IN_APP);
        n.setTitle(title);
        n.setMessage(message);
        n.setRead(false);
        n.setStatus(NotificationStatus.SENT);
        n.setReferenceType(referenceType);
        n.setReferenceId(referenceId);
        notificationRepo.save(n);
    }
}
