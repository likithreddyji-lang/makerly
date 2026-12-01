package com.makerly.dto.chat;

import com.makerly.entity.ChatIntent;

public record ChatResponse(
        String answer,
        ChatIntent intent,
        boolean refused
) {}
