package com.makerly.service.chat;

public interface ChatbotLlmGateway {
    String ask(String systemPrompt, String userPrompt);
}
