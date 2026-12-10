package com.makerly.service.notification;

import com.makerly.config.AppProperties;
import com.makerly.entity.Notification;
import com.makerly.entity.NotificationChannel;
import com.makerly.entity.NotificationStatus;
import com.makerly.entity.User;
import com.makerly.repository.NotificationRepository;
import com.makerly.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dispatches emails asynchronously in an isolated transaction so SMTP latency or
 * connection errors never delay or roll back main business transactions.
 */
@Service
public class AsyncEmailDispatcher {

    private static final Logger log = LoggerFactory.getLogger(AsyncEmailDispatcher.class);

    private final NotificationRepository notificationRepo;
    private final UserRepository userRepo;
    private final AppProperties properties;
    private final JavaMailSender mailSender;

    public AsyncEmailDispatcher(NotificationRepository notificationRepo,
                                UserRepository userRepo,
                                AppProperties properties,
                                @Autowired(required = false) JavaMailSender mailSender) {
        this.notificationRepo = notificationRepo;
        this.userRepo = userRepo;
        this.properties = properties;
        this.mailSender = mailSender;
    }

    @Async("mailTaskExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sendEmailAsync(Long userId,
                               String userEmail,
                               String title,
                               String message,
                               String referenceType,
                               Long referenceId) {
        sendEmailSync(userId, userEmail, title, message, referenceType, referenceId);
    }

    /**
     * Synchronous email dispatch helper used by async execution and unit tests.
     */
    public void sendEmailSync(Long userId,
                       String userEmail,
                       String title,
                       String message,
                       String referenceType,
                       Long referenceId) {
        if (properties.mail() != null && !properties.mail().enabled()) {
            log.info("Email delivery disabled (MAIL_ENABLED=false); skipping email for user {} [{}]", userId, title);
            return;
        }

        NotificationStatus status;
        if (mailSender == null) {
            log.info("Email delivery skipped (JavaMailSender not configured) for user {} [{}]", userId, title);
            status = NotificationStatus.FAILED;
        } else {
            try {
                SimpleMailMessage mail = new SimpleMailMessage();
                String from = properties.mail() != null && properties.mail().from() != null
                        ? properties.mail().from() : "no-reply@makerly.in";
                mail.setFrom(from);
                mail.setTo(userEmail);
                mail.setSubject("Makerly: " + title);
                mail.setText(message);
                mailSender.send(mail);
                status = NotificationStatus.SENT;
            } catch (Exception e) {
                log.warn("Email delivery failed for user {} [{}]: {}", userId, title, e.getMessage());
                status = NotificationStatus.FAILED;
            }
        }

        try {
            User user = userRepo.findById(userId).orElse(null);
            if (user == null) {
                return;
            }
            Notification n = new Notification();
            n.setUser(user);
            n.setChannel(NotificationChannel.EMAIL);
            n.setTitle(title);
            n.setMessage(message);
            n.setRead(true);
            n.setStatus(status);
            n.setReferenceType(referenceType);
            n.setReferenceId(referenceId);
            notificationRepo.save(n);
        } catch (Exception e) {
            log.warn("Could not record email notification log for user {}: {}", userId, e.getMessage());
        }
    }
}
