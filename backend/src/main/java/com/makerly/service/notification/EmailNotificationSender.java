package com.makerly.service.notification;

import com.makerly.config.AppProperties;
import com.makerly.entity.NotificationChannel;
import com.makerly.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Email notification channel backed by AsyncEmailDispatcher and controlled by MAIL_ENABLED.
 */
@Component
public class EmailNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationSender.class);

    private final AppProperties properties;
    private final AsyncEmailDispatcher asyncEmailDispatcher;

    public EmailNotificationSender(AppProperties properties, AsyncEmailDispatcher asyncEmailDispatcher) {
        this.properties = properties;
        this.asyncEmailDispatcher = asyncEmailDispatcher;
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public boolean isEnabled() {
        return properties.mail() == null || properties.mail().enabled();
    }

    @Override
    public void send(User user, String title, String message, String referenceType, Long referenceId) {
        if (!isEnabled()) {
            log.info("Email delivery disabled (MAIL_ENABLED=false); skipping email for user {} [{}]",
                    user.getId(), title);
            return;
        }

        Long userId = user.getId();
        String email = user.getEmail();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    asyncEmailDispatcher.sendEmailAsync(userId, email, title, message, referenceType, referenceId);
                }
            });
        } else {
            asyncEmailDispatcher.sendEmailAsync(userId, email, title, message, referenceType, referenceId);
        }
    }
}
