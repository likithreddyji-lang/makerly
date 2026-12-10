package com.makerly;

import com.makerly.entity.*;
import com.makerly.event.OrderStatusChangedEvent;
import com.makerly.event.SellerStatusChangedEvent;
import com.makerly.repository.NotificationRepository;
import com.makerly.repository.UserRepository;
import com.makerly.security.JwtService;
import com.makerly.service.notification.NotificationSender;
import com.makerly.service.notification.WhatsAppNotificationSender;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private ApplicationEventPublisher eventPublisher;
    @Autowired private List<NotificationSender> senders;
    @Autowired private JwtService jwtService;

    @Test
    void inAppNotificationsAndChannelAbstractionsWork() throws Exception {
        User user = new User();
        user.setEmail("notif-s8@makerly.in");
        user.setFullName("Notif User");
        user.setPasswordHash("h");
        user.setRole(Role.BUYER);
        user.setStatus(UserStatus.ACTIVE);
        user = userRepository.save(user);
        String token = jwtService.generateAccessToken(user);

        // Verify WhatsApp is a disabled stub behind NotificationSender
        assertThat(senders.stream().anyMatch(s -> s instanceof WhatsAppNotificationSender && !s.isEnabled())).isTrue();

        eventPublisher.publishEvent(new SellerStatusChangedEvent(
                user.getId(), 10L, "Terracotta Hands", SellerStatus.APPROVED, null));
        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                user.getId(), 20L, "MKL-NOTIF1", OrderStatus.SHIPPED));

        mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(2))
                .andExpect(jsonPath("$.items.length()").value(2));

        mockMvc.perform(post("/api/notifications/read-all")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));

        // Ensure async EMAIL channel attempts were also logged alongside IN_APP (never WHATSAPP)
        long deadline = System.currentTimeMillis() + 5_000;
        List<Notification> emailLogs = List.of();
        while (System.currentTimeMillis() < deadline) {
            emailLogs = notificationRepository
                    .findByUserIdAndChannelOrderByCreatedAtDesc(user.getId(), NotificationChannel.EMAIL);
            if (emailLogs.size() >= 2) {
                break;
            }
            Thread.sleep(50);
        }
        assertThat(emailLogs).hasSize(2);
    }
}
