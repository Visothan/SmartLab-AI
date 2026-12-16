package com.smartlab.business.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class GeminiService {

    private static final Logger log = LoggerFactory.getLogger(GeminiService.class);

    @Value("${gemini.api.key:}")
    private String apiKey;

    @Value("${gemini.model:gemini-1.5-flash}")
    private String modelName;

    private final RestTemplate restTemplate;

    public GeminiService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank() && !"your-gemini-api-key-here".equals(apiKey.trim());
    }

    public String getModelName() {
        return modelName;
    }

    @SuppressWarnings("unchecked")
    public String generateResponse(String systemInstructionText, String userPrompt, List<Map<String, String>> history) {
        if (!isConfigured()) {
            log.debug("GEMINI_API_KEY not configured; returning grounded DB summary.");
            return null;
        }

        // API key passed strictly server-side; never logged or exposed to frontend
        String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                + modelName + ":generateContent?key=" + apiKey.trim();

        List<Map<String, Object>> contents = new ArrayList<>();
        if (history != null) {
            int start = Math.max(0, history.size() - 10);
            for (int i = start; i < history.size(); i++) {
                Map<String, String> turn = history.get(i);
                String role = "model".equalsIgnoreCase(turn.get("role")) ? "model" : "user";
                String text = turn.getOrDefault("text", "");
                if (!text.isBlank()) {
                    contents.add(Map.of("role", role, "parts", List.of(Map.of("text", text))));
                }
            }
        }
        contents.add(Map.of("role", "user", "parts", List.of(Map.of("text", userPrompt))));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("system_instruction", Map.of("parts", List.of(Map.of("text", systemInstructionText))));
        payload.put("contents", contents);
        payload.put("generationConfig", Map.of("temperature", 0.2, "maxOutputTokens", 512));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        try {
            ResponseEntity<Map> resp = restTemplate.exchange(
                    url, HttpMethod.POST, new HttpEntity<>(payload, headers), Map.class);
            Map<String, Object> body = resp.getBody();
            if (body != null && body.get("candidates") instanceof List<?> candidates && !candidates.isEmpty()) {
                Map<String, Object> first = (Map<String, Object>) candidates.get(0);
                Map<String, Object> content = (Map<String, Object>) first.get("content");
                if (content != null && content.get("parts") instanceof List<?> parts && !parts.isEmpty()) {
                    Map<String, Object> part = (Map<String, Object>) parts.get(0);
                    return String.valueOf(part.get("text"));
                }
            }
        } catch (Exception ex) {
            log.error("Gemini API invocation failed (key omitted): {}", ex.getMessage());
        }
        return null;
    }
}
