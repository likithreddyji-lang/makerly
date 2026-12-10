package com.makerly.service.notification;

import com.makerly.dto.notification.NotificationDto;
import com.makerly.entity.*;
import com.makerly.event.OrderStatusChangedEvent;
import com.makerly.event.SellerStatusChangedEvent;
import com.makerly.exception.ForbiddenException;
import com.makerly.exception.ResourceNotFoundException;
import com.makerly.repository.NotificationRepository;
import com.makerly.repository.UserRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(NotificationService.class);

    private final List<NotificationSender> senders;
    private final NotificationRepository notificationRepo;
    private final UserRepository userRepo;

    public NotificationService(List<NotificationSender> senders,
                               NotificationRepository notificationRepo,
                               UserRepository userRepo) {
        this.senders = senders;
        this.notificationRepo = notificationRepo;
        this.userRepo = userRepo;
    }

    @EventListener
    @Transactional
    public void onSellerStatusChanged(SellerStatusChangedEvent event) {
        if (event.newStatus() == SellerStatus.APPROVED) {
            notifyUser(event.userId(),
                    "Seller Application Approved",
                    "Congratulations! '" + event.businessName() + "' is now verified and approved on Makerly.",
                    "SELLER_PROFILE", event.sellerId());
        } else if (event.newStatus() == SellerStatus.REJECTED) {
            notifyUser(event.userId(),
                    "Seller Application Update",
                    "Your application for '" + event.businessName() + "' was not approved: " + event.reason(),
                    "SELLER_PROFILE", event.sellerId());
        }
    }

    @EventListener
    @Transactional
    public void onOrderStatusChanged(OrderStatusChangedEvent event) {
        String title;
        String message;
        switch (event.newStatus()) {
            case PAID -> {
                title = "Order Placed";
                message = "Your order " + event.orderNumber() + " has been placed and payment is confirmed.";
            }
            case SHIPPED -> {
                title = "Order Shipped";
                message = "Good news! Your order " + event.orderNumber() + " has been shipped by the maker.";
            }
            case DELIVERED -> {
                title = "Order Delivered";
                message = "Your order " + event.orderNumber() + " has been delivered. We hope you love it!";
            }
            default -> {
                return;
            }
        }
        notifyUser(event.buyerId(), title, message, "ORDER", event.orderId());
    }

    @Transactional
    public void notifyUser(Long userId, String title, String message, String refType, Long refId) {
        User user = userRepo.findById(userId).orElse(null);
        if (user == null) {
            return;
        }
        for (NotificationSender sender : senders) {
            if (!sender.isEnabled()) {
                if (sender.channel() == NotificationChannel.EMAIL) {
                    log.info("Email delivery disabled (MAIL_ENABLED=false); skipping email for user {} [{}]",
                            user.getId(), title);
                }
                continue;
            }
            if (sender.channel() == NotificationChannel.IN_APP) {
                sender.send(user, title, message, refType, refId);
            } else {
                try {
                    sender.send(user, title, message, refType, refId);
                } catch (Exception e) {
                    log.warn("Notification dispatch failed on channel {} for user {}: {}",
                            sender.channel(), user.getId(), e.getMessage());
                }
            }
        }
    }

    @Transactional(readOnly = true)
    public NotificationDto.NotificationListResponse listMyInApp(Long userId) {
        List<NotificationDto> items = notificationRepo
                .findByUserIdAndChannelOrderByCreatedAtDesc(userId, NotificationChannel.IN_APP)
                .stream()
                .map(NotificationDto::from)
                .toList();
        long unread = notificationRepo.countByUserIdAndChannelAndIsReadFalse(userId, NotificationChannel.IN_APP);
        return new NotificationDto.NotificationListResponse(unread, items);
    }

    @Transactional
    public NotificationDto markRead(Long notificationId, Long userId) {
        Notification n = notificationRepo.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        if (!n.getUser().getId().equals(userId)) {
            throw new ForbiddenException("You cannot access another user's notification.");
        }
        n.setRead(true);
        return NotificationDto.from(notificationRepo.save(n));
    }

    @Transactional
    public void markAllRead(Long userId) {
        notificationRepo.markAllRead(userId, NotificationChannel.IN_APP);
    }
}
