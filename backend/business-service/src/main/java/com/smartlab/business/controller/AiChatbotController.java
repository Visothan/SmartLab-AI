package com.smartlab.business.controller;

import com.smartlab.business.dto.DashboardAiDtos.ChatRequest;
import com.smartlab.business.dto.DashboardAiDtos.ChatResponse;
import com.smartlab.business.security.SecurityUtils;
import com.smartlab.business.service.AiService;
import com.smartlab.business.service.GeminiService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/business/ai")
public class AiChatbotController {

    private final AiService aiService;
    private final GeminiService geminiService;

    public AiChatbotController(AiService aiService, GeminiService geminiService) {
        this.aiService = aiService;
        this.geminiService = geminiService;
    }

    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        return ResponseEntity.ok(aiService.chat(request, SecurityUtils.currentUser()));
    }

    @GetMapping("/models")
    public ResponseEntity<Map<String, Object>> models() {
        return ResponseEntity.ok(Map.of(
                "defaultModel", geminiService.getModelName(),
                "availableModels", List.of("gemini-1.5-flash"),
                "geminiConfigured", geminiService.isConfigured()
        ));
    }
}
