package com.makerly.service.notification;

import com.makerly.entity.NotificationChannel;
import com.makerly.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * WhatsApp notification stub behind the NotificationSender interface for future integration.
 */
@Component
public class WhatsAppNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppNotificationSender.class);

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.WHATSAPP;
    }

    @Override
    public boolean isEnabled() {
        return false;
    }

    @Override
    public void send(User user, String title, String message, String referenceType, Long referenceId) {
        log.debug("WhatsApp stub invoked (not enabled) for user {} [{}]", user.getId(), title);
    }
}
