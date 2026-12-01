package com.makerly.service.notification;

import com.makerly.config.AppProperties;
import com.makerly.entity.*;
import com.makerly.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class EmailNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationSender.class);

    private final NotificationRepository notificationRepo;
    private final AppProperties properties;
    private final JavaMailSender mailSender;

    public EmailNotificationSender(NotificationRepository notificationRepo,
                                   AppProperties properties,
                                   @Autowired(required = false) JavaMailSender mailSender) {
        this.notificationRepo = notificationRepo;
        this.properties = properties;
        this.mailSender = mailSender;
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public void send(User user, String title, String message, String referenceType, Long referenceId) {
        Notification n = new Notification();
        n.setUser(user);
        n.setChannel(NotificationChannel.EMAIL);
        n.setTitle(title);
        n.setMessage(message);
        n.setRead(true);
        n.setReferenceType(referenceType);
        n.setReferenceId(referenceId);

        if (mailSender == null) {
            n.setStatus(NotificationStatus.FAILED);
            notificationRepo.save(n);
            return;
        }

        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            String from = properties.mail() != null && properties.mail().from() != null
                    ? properties.mail().from() : "no-reply@makerly.in";
            mail.setFrom(from);
            mail.setTo(user.getEmail());
            mail.setSubject("Makerly: " + title);
            mail.setText(message);
            mailSender.send(mail);
            n.setStatus(NotificationStatus.SENT);
        } catch (Exception e) {
            log.warn("Email delivery failed for user {}: {}", user.getId(), e.getMessage());
            n.setStatus(NotificationStatus.FAILED);
        }
        notificationRepo.save(n);
    }
}
