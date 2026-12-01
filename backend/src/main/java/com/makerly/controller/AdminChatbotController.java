package com.makerly.controller;

import com.makerly.dto.chat.ChatLogDto;
import com.makerly.dto.chat.PolicyIngestResponse;
import com.makerly.security.SecurityUtils;
import com.makerly.service.chat.ChatbotService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/chatbot")
@PreAuthorize("hasRole('ADMIN')")
public class AdminChatbotController {

    private final ChatbotService chatbotService;

    public AdminChatbotController(ChatbotService chatbotService) {
        this.chatbotService = chatbotService;
    }

    @PostMapping("/ingest")
    public ResponseEntity<PolicyIngestResponse> ingestPolicies() {
        return ResponseEntity.ok(chatbotService.ingestPolicies(SecurityUtils.currentPrincipal().getId()));
    }

    @GetMapping("/logs")
    public ResponseEntity<List<ChatLogDto>> recentLogs() {
        return ResponseEntity.ok(chatbotService.recentLogs());
    }
}
