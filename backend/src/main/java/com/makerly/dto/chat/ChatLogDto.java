package com.makerly.dto.chat;

import com.makerly.entity.ChatIntent;
import com.makerly.entity.ChatLog;
import java.time.Instant;

public record ChatLogDto(
        Long id,
        Long userId,
        String sessionId,
        String question,
        String answer,
        ChatIntent intent,
        boolean refused,
        Instant createdAt
) {
    public static ChatLogDto from(ChatLog log) {
        return new ChatLogDto(
                log.getId(),
                log.getUserId(),
                log.getSessionId(),
                log.getQuestion(),
                log.getAnswer(),
                log.getIntent(),
                log.isRefused(),
                log.getCreatedAt()
        );
    }
}
