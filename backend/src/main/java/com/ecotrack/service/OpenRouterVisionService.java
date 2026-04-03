package com.ecotrack.service;

import com.ecotrack.model.dto.AiScanResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class OpenRouterVisionService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${ai.openrouter.api-key:}")
    private String apiKey;

    @Value("${ai.openrouter.base-url:https://openrouter.ai/api/v1}")
    private String baseUrl;

    @Value("${ai.openrouter.model:openai/gpt-4o-mini}")
    private String model;

    private static final String SYSTEM_PROMPT = """
            You are an expert waste classification system. Analyze the provided image.
            You must respond ONLY with a raw JSON object containing the following keys:
            - "identified_item" (string): What the item appears to be
            - "category" (string, one of: organic, plastic, paper, glass, metal, electronics, hazardous, mixed)
            - "recyclable" (boolean): Whether this item can be recycled
            - "estimated_weight_kg" (number): Estimated weight in kilograms (0.01 to 50.0)
            - "disposal_instructions" (string): Brief instructions on how to properly dispose of this item
            - "confidence" (number): Your confidence level from 0.0 to 1.0

            Do not include markdown formatting, code blocks, or explanations. Return ONLY the raw JSON.
            """;

    public AiScanResult scanImage(String imageBase64, String mimeType) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("OpenRouter API key not configured, returning fallback result");
            return createFallbackResult();
        }

        try {
            String dataUrl = "data:" + (mimeType != null ? mimeType : "image/jpeg") + ";base64," + imageBase64;

            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("model", model);

            List<Map<String, Object>> messages = List.of(
                    Map.of("role", "system", "content", SYSTEM_PROMPT),
                    Map.of("role", "user", "content", List.of(
                            Map.of("type", "image_url", "image_url", Map.of("url", dataUrl))
                    ))
            );
            requestBody.put("messages", messages);
            requestBody.put("temperature", 0.1);
            requestBody.put("max_tokens", 500);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + apiKey);
            headers.set("HTTP-Referer", "http://localhost:3015");
            headers.set("X-Title", "EcoTrack AI Pro");

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    baseUrl + "/chat/completions",
                    HttpMethod.POST,
                    entity,
                    String.class
            );

            if (response.getStatusCode() != HttpStatus.OK || response.getBody() == null) {
                log.error("OpenRouter API returned status: {} - body: {}", response.getStatusCode(), response.getBody());
                return createFallbackResult();
            }

            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode choices = root.path("choices");

            if (choices.isEmpty() || !choices.isArray()) {
                log.error("No choices in OpenRouter response: {}", response.getBody());
                return createFallbackResult();
            }

            String content = choices.get(0).path("message").path("content").asText("");

            content = content.replaceAll("```json\\s*", "").replaceAll("```\\s*$", "").trim();

            AiScanResult result = objectMapper.readValue(content, AiScanResult.class);
            log.info("AI Vision scan result: {} ({})", result.getIdentifiedItem(), result.getCategory());
            return result;

        } catch (Exception e) {
            log.error("OpenRouter vision scan failed: {}", e.getMessage());
            return createFallbackResult();
        }
    }

    private AiScanResult createFallbackResult() {
        return AiScanResult.builder()
                .identifiedItem("Unable to identify")
                .category("mixed")
                .recyclable(false)
                .estimatedWeightKg(0.5)
                .disposalInstructions("Please consult local waste management guidelines.")
                .confidence(0.0)
                .build();
    }
}
