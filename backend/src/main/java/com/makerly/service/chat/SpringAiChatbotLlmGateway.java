package com.makerly.service.chat;

import com.makerly.config.AppProperties;
import com.makerly.exception.ConfigurationException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Invokes Gemini via Spring AI ChatClient with live MySQL tools attached.
 */
@Service
public class SpringAiChatbotLlmGateway implements ChatbotLlmGateway {

    private final ChatModel chatModel;
    private final MakerlyChatTools chatTools;
    private final AppProperties properties;

    public SpringAiChatbotLlmGateway(@Autowired(required = false) ChatModel chatModel,
                                     MakerlyChatTools chatTools,
                                     AppProperties properties) {
        this.chatModel = chatModel;
        this.chatTools = chatTools;
        this.properties = properties;
    }

    @Override
    public String ask(String systemPrompt, String userPrompt) {
        String key = properties.ai() != null ? properties.ai().geminiApiKey() : null;
        if (key == null || key.isBlank() || "not-configured".equals(key)) {
            throw new ConfigurationException("Gemini API key is missing. Set GEMINI_API_KEY in environment.");
        }
        if (chatModel == null) {
            throw new ConfigurationException("Gemini ChatModel is not available. Verify GEMINI_API_KEY configuration.");
        }

        return ChatClient.create(chatModel)
                .prompt()
                .system(systemPrompt)
                .user(userPrompt)
                .tools(chatTools)
                .call()
                .content();
    }
}
