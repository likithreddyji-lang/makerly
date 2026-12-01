package com.makerly.repository;

import com.makerly.entity.Notification;
import com.makerly.entity.NotificationChannel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserIdAndChannelOrderByCreatedAtDesc(Long userId, NotificationChannel channel);
    long countByUserIdAndChannelAndIsReadFalse(Long userId, NotificationChannel channel);

    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true WHERE n.user.id = :userId AND n.channel = :channel AND n.isRead = false")
    void markAllRead(@Param("userId") Long userId, @Param("channel") NotificationChannel channel);
}
