package com.makerly.controller;

import com.makerly.dto.notification.NotificationDto;
import com.makerly.security.SecurityUtils;
import com.makerly.service.notification.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<NotificationDto.NotificationListResponse> listMine() {
        return ResponseEntity.ok(notificationService.listMyInApp(SecurityUtils.currentPrincipal().getId()));
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<NotificationDto> markRead(@PathVariable Long notificationId) {
        return ResponseEntity.ok(notificationService.markRead(
                notificationId, SecurityUtils.currentPrincipal().getId()));
    }

    @PostMapping("/read-all")
    public ResponseEntity<Void> markAllRead() {
        notificationService.markAllRead(SecurityUtils.currentPrincipal().getId());
        return ResponseEntity.noContent().build();
    }
}
