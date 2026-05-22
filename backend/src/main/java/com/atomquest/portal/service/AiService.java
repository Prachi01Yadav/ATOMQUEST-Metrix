package com.atomquest.portal.service;

import com.atomquest.portal.config.AtomQuestProperties;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Mirrors FastAPI {@code ai_service.py} — mock fallbacks in mock mode, Anthropic Claude via WebClient in live mode.
 */
@Service
@Slf4j
public class AiService {

    public static final String AI_CACHE = "aiResponses";

    private final IntegrationModeService integrationModeService;
    private final AtomQuestProperties properties;
    private final WebClient anthropicWebClient;
    private final ObjectMapper objectMapper;

    public AiService(
            IntegrationModeService integrationModeService,
            AtomQuestProperties properties,
            @Qualifier("anthropicWebClient") WebClient anthropicWebClient,
            ObjectMapper objectMapper
    ) {
        this.integrationModeService = integrationModeService;
        this.properties = properties;
        this.anthropicWebClient = anthropicWebClient;
        this.objectMapper = objectMapper;
    }

    @Cacheable(cacheNames = AI_CACHE, key = "'score:' + T(com.atomquest.portal.service.AiService).cacheDigest(#payload)")
    public Map<String, Object> scoreGoal(Map<String, Object> payload) {
        Map<String, Object> fallback = Map.of(
                "score", 7,
                "issues", List.of(),
                "suggestions", List.of("Add measurable target and deadline for stronger SMART alignment."));

        if (!integrationModeService.isAiLive()) {
            return fallback;
        }

        return callClaudeJson(
                "Return JSON only: {score:0-10, issues:[], suggestions:[]}",
                writeJson(payload),
                fallback);
    }

    @Cacheable(cacheNames = AI_CACHE, key = "'parse:' + T(com.atomquest.portal.service.AiService).cacheDigest(#text)")
    public Map<String, Object> parseNaturalLanguage(String text) {
        Map<String, Object> fallback = new LinkedHashMap<>();
        fallback.put("title", text.length() > 80 ? text.substring(0, 80) : text);
        fallback.put("uom_type", "numeric_min");
        fallback.put("target_value", 10);
        fallback.put("thrust_area_suggestion", "Operations");

        if (!integrationModeService.isAiLive()) {
            return fallback;
        }

        return callClaudeJson(
                "Extract goal fields as JSON: title, uom_type (numeric_min|numeric_max|timeline|zero), target_value, thrust_area_suggestion",
                text,
                fallback);
    }

    @Cacheable(cacheNames = AI_CACHE, key = "'risk:' + T(com.atomquest.portal.service.AiService).cacheDigest(#goalsPayload)")
    public List<Map<String, Object>> riskAnalysis(List<Map<String, Object>> goalsPayload) {
        List<Map<String, Object>> fallback = new ArrayList<>();
        goalsPayload.stream().limit(3).forEach(goal -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("goal_title", goal.getOrDefault("title", "Goal"));
            item.put("risk_level", "medium");
            item.put("reasoning", "Insufficient trajectory data; monitor Q2 actuals.");
            fallback.add(item);
        });

        if (!integrationModeService.isAiLive()) {
            return fallback;
        }

        Map<String, Object> parsed = callClaudeJson(
                "Return JSON array: [{goal_title, risk_level: high|medium|low, reasoning}]",
                writeJson(goalsPayload),
                Map.of("_array", fallback));

        if (parsed.containsKey("_array")) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> array = (List<Map<String, Object>>) parsed.get("_array");
            return array;
        }

        if (parsed.get("result") instanceof List<?> list) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> typed = (List<Map<String, Object>>) list;
            return typed;
        }

        return fallback;
    }

    @Cacheable(cacheNames = AI_CACHE, key = "'insight:' + T(com.atomquest.portal.service.AiService).cacheDigest(#payload)")
    public Map<String, Object> checkinInsights(Map<String, Object> payload) {
        Map<String, Object> fallback = new LinkedHashMap<>();
        fallback.put("tone", "neutral");
        fallback.put("summary", "Employee reports steady progress.");
        fallback.put("action_items", List.of("Review blockers in 1:1"));
        fallback.put("needs_support", false);

        if (!integrationModeService.isAiLive()) {
            return fallback;
        }

        return callClaudeJson(
                "Return JSON: {tone, summary, action_items:[], needs_support:bool}",
                writeJson(payload),
                fallback);
    }

    public static String cacheDigest(Object payload) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(String.valueOf(payload).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed).substring(0, 16);
        } catch (NoSuchAlgorithmException ex) {
            return String.valueOf(payload.hashCode());
        }
    }

    private Map<String, Object> callClaudeJson(String systemPrompt, String userMessage, Map<String, Object> fallback) {
        try {
            String apiKey = properties.getIntegrations().getAi().getAnthropicApiKey();
            if (apiKey == null || apiKey.isBlank()) {
                return fallback;
            }

            Map<String, Object> requestBody = Map.of(
                    "model", properties.getIntegrations().getAi().getAnthropicModel(),
                    "max_tokens", 1024,
                    "system", systemPrompt,
                    "messages", List.of(Map.of("role", "user", "content", userMessage)));

            String responseBody = anthropicWebClient.post()
                    .uri("/v1/messages")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode content = root.path("content");
            if (content.isArray() && !content.isEmpty()) {
                String text = content.get(0).path("text").asText("{}");
                JsonNode parsed = objectMapper.readTree(extractJson(text));
                if (parsed.isArray()) {
                    Map<String, Object> wrapper = new LinkedHashMap<>();
                    wrapper.put("_array", objectMapper.convertValue(parsed, new TypeReference<List<Map<String, Object>>>() {}));
                    return wrapper;
                }
                return objectMapper.convertValue(parsed, new TypeReference<Map<String, Object>>() {});
            }
        } catch (Exception ex) {
            log.warn("AI call failed, using fallback: {}", ex.getMessage());
        }
        return fallback;
    }

    private String extractJson(String text) {
        int start = text.indexOf('{');
        int arrayStart = text.indexOf('[');
        if (arrayStart >= 0 && (start < 0 || arrayStart < start)) {
            int end = text.lastIndexOf(']');
            return end >= arrayStart ? text.substring(arrayStart, end + 1) : text;
        }
        if (start >= 0) {
            int end = text.lastIndexOf('}');
            return end >= start ? text.substring(start, end + 1) : text;
        }
        return text;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            return String.valueOf(value);
        }
    }
}
