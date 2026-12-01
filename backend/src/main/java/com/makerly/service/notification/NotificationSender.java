package com.makerly.service.notification;

import com.makerly.entity.NotificationChannel;
import com.makerly.entity.User;

public interface NotificationSender {
    NotificationChannel channel();
    boolean isEnabled();
    void send(User user, String title, String message, String referenceType, Long referenceId);
}
