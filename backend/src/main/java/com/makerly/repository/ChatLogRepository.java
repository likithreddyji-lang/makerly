package com.makerly.repository;

import com.makerly.entity.ChatLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatLogRepository extends JpaRepository<ChatLog, Long> {
    List<ChatLog> findTop50ByOrderByCreatedAtDesc();
}
