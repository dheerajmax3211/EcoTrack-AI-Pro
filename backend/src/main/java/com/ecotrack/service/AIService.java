package com.ecotrack.service;

import com.ecotrack.model.dto.CategorizeRequest;
import com.ecotrack.model.dto.InsightDTO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

import static com.ecotrack.jooq.tables.AiInsights.AI_INSIGHTS;
import static com.ecotrack.jooq.tables.WasteEntries.WASTE_ENTRIES;
import static com.ecotrack.jooq.tables.WasteCategories.WASTE_CATEGORIES;
import static com.ecotrack.jooq.tables.EnvironmentalImpacts.ENVIRONMENTAL_IMPACTS;
import static com.ecotrack.jooq.tables.RecyclingGoals.RECYCLING_GOALS;
import static org.jooq.impl.DSL.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class AIService {

    private final DSLContext dsl;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${ai.openrouter.api-key:}")
    private String openRouterApiKey;

    @Value("${ai.openrouter.base-url:https://openrouter.ai/api/v1}")
    private String openRouterBaseUrl;

    @Value("${ai.openrouter.model:openai/gpt-4o-mini}")
    private String openRouterModel;

    private UUID getCurrentUserId() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        var user = dsl.selectFrom(com.ecotrack.jooq.tables.Users.USERS)
                .where(com.ecotrack.jooq.tables.Users.USERS.USERNAME.eq(username))
                .fetchOne();
        if (user == null) throw new RuntimeException("User not found: " + username);
        return user.getId();
    }

    /**
     * ACTUAL AI: Sends user's waste data to OpenRouter and gets real personalized insights.
     * No more hardcoded if/else statements.
     */
    @Transactional
    public List<InsightDTO> generateInsights() {
        UUID userId = getCurrentUserId();

        // Gather real user data
        var stats = dsl.select(
                        coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO),
                        count(),
                        coalesce(sum(WASTE_ENTRIES.WEIGHT_KG).filterWhere(
                                WASTE_ENTRIES.DISPOSAL_METHOD.in("recycle", "upcycle", "special_recycling")), BigDecimal.ZERO),
                        coalesce(sum(WASTE_ENTRIES.WEIGHT_KG).filterWhere(
                                WASTE_ENTRIES.DISPOSAL_METHOD.eq("compost")), BigDecimal.ZERO),
                        coalesce(sum(WASTE_ENTRIES.WEIGHT_KG).filterWhere(
                                WASTE_ENTRIES.DISPOSAL_METHOD.eq("landfill")), BigDecimal.ZERO)
                )
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull()))
                .fetchOne();

        BigDecimal totalWeight = stats.value1();
        long totalEntries = stats.value2();
        BigDecimal recycledWeight = stats.value3();
        BigDecimal compostedWeight = stats.value4();
        BigDecimal landfillWeight = stats.value5();

        // Get category breakdown
        var categoryBreakdown = dsl.select(
                        WASTE_CATEGORIES.NAME,
                        coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO)
                )
                .from(WASTE_ENTRIES)
                .leftJoin(WASTE_CATEGORIES).on(WASTE_ENTRIES.CATEGORY_ID.eq(WASTE_CATEGORIES.ID))
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull()))
                .groupBy(WASTE_CATEGORIES.NAME)
                .fetch();

        StringBuilder categoryData = new StringBuilder();
        for (var row : categoryBreakdown) {
            categoryData.append(String.format("- %s: %s kg%n",
                    row.get(WASTE_CATEGORIES.NAME), row.value2()));
        }

        // Get active goals
        var goals = dsl.selectFrom(RECYCLING_GOALS)
                .where(RECYCLING_GOALS.USER_ID.eq(userId)
                        .and(RECYCLING_GOALS.IS_ACTIVE.eq(true)))
                .fetch();

        StringBuilder goalsData = new StringBuilder();
        for (var goal : goals) {
            goalsData.append(String.format("- %s: %s/%s kg (completed: %s)%n",
                    goal.getName(), goal.getCurrentKg(), goal.getTargetKg(), goal.getIsCompleted()));
        }

        // Get environmental impact
        var impact = dsl.select(
                        coalesce(sum(ENVIRONMENTAL_IMPACTS.CO2_SAVED_KG), BigDecimal.ZERO),
                        coalesce(sum(ENVIRONMENTAL_IMPACTS.WATER_SAVED_LITERS), BigDecimal.ZERO),
                        coalesce(sum(ENVIRONMENTAL_IMPACTS.ENERGY_SAVED_KWH), BigDecimal.ZERO)
                )
                .from(ENVIRONMENTAL_IMPACTS)
                .join(WASTE_ENTRIES).on(ENVIRONMENTAL_IMPACTS.WASTE_ENTRY_ID.eq(WASTE_ENTRIES.ID))
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull()))
                .fetchOne();

        String userDataPrompt = String.format("""
                Here is a user's waste tracking data. Analyze it and provide 3-5 personalized, actionable insights.
                
                TOTAL WASTE: %s kg across %d entries
                RECYCLED: %s kg
                COMPOSTED: %s kg
                LANDFILL: %s kg
                
                CATEGORY BREAKDOWN:
                %s
                ACTIVE GOALS:
                %s
                ENVIRONMENTAL IMPACT:
                - CO2 Saved: %s kg
                - Water Saved: %s liters
                - Energy Saved: %s kWh
                
                Provide your response as a JSON array of insight objects. Each object must have:
                - "insightType": one of "RECYCLING_RATE", "LANDFILL_REDUCTION", "TOP_CATEGORY", "GOAL_PROGRESS", "TREND", "SUMMARY", "WATER_SAVING", "ENERGY_SAVING"
                - "title": A short, engaging title (max 50 chars)
                - "recommendation": A personalized, specific recommendation based on THIS user's data (not generic advice)
                - "priority": "HIGH", "MEDIUM", or "LOW"
                - "category": the waste category this relates to, or "general"
                - "tips": A specific, actionable tip (not generic)
                
                Be specific to this user's data. If they recycle 90%% of their waste, praise them. If they send 80%% to landfill, warn them. Give real numbers from their data.
                """,
                totalWeight, totalEntries,
                recycledWeight, compostedWeight, landfillWeight,
                categoryData.length() > 0 ? categoryData.toString() : "No data yet",
                goalsData.length() > 0 ? goalsData.toString() : "No goals set",
                impact != null ? impact.value1() : 0,
                impact != null ? impact.value2() : 0,
                impact != null ? impact.value3() : 0
        );

        List<InsightDTO> insights = new ArrayList<>();

        if (openRouterApiKey != null && !openRouterApiKey.isBlank()) {
            try {
                insights = callOpenRouterForInsights(userDataPrompt, userId);
            } catch (Exception e) {
                log.error("OpenRouter insights failed, falling back to rule-based: {}", e.getMessage());
                insights = generateRuleBasedInsights(userId, totalWeight, totalEntries,
                        recycledWeight, compostedWeight, landfillWeight, categoryBreakdown, goals);
            }
        } else {
            log.warn("OpenRouter API key not configured, using rule-based insights");
            insights = generateRuleBasedInsights(userId, totalWeight, totalEntries,
                    recycledWeight, compostedWeight, landfillWeight, categoryBreakdown, goals);
        }

        return insights;
    }

    private List<InsightDTO> callOpenRouterForInsights(String userDataPrompt, UUID userId) throws Exception {
        String systemPrompt = """
                You are an expert environmental sustainability analyst. Analyze the user's waste tracking data and provide personalized, actionable insights.
                Be specific to their data — use their actual numbers. Be encouraging when they're doing well, and constructive when they need to improve.
                Respond ONLY with a valid JSON array. No markdown, no explanations.
                """;

        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", openRouterModel);
        requestBody.put("messages", List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userDataPrompt)
        ));
        requestBody.put("temperature", 0.7);
        requestBody.put("max_tokens", 1500);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + openRouterApiKey);
        headers.set("HTTP-Referer", "http://localhost:3015");
        headers.set("X-Title", "EcoTrack AI Pro");

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        ResponseEntity<String> response = restTemplate.exchange(
                openRouterBaseUrl + "/chat/completions",
                HttpMethod.POST,
                entity,
                String.class
        );

        if (response.getStatusCode() != HttpStatus.OK || response.getBody() == null) {
            throw new RuntimeException("OpenRouter returned " + response.getStatusCode());
        }

        JsonNode root = objectMapper.readTree(response.getBody());
        JsonNode choices = root.path("choices");

        if (choices.isEmpty()) {
            throw new RuntimeException("No choices in OpenRouter response");
        }

        String content = choices.get(0).path("message").path("content").asText("");
        content = content.replaceAll("```json\\s*", "").replaceAll("```\\s*$", "").trim();

        JsonNode insightsArray = objectMapper.readTree(content);
        List<InsightDTO> insights = new ArrayList<>();

        for (JsonNode node : insightsArray) {
            // Serialize tips array as JSON string for storage
            String tipsJson = "";
            JsonNode tipsNode = node.path("tips");
            if (tipsNode.isArray() && tipsNode.size() > 0) {
                tipsJson = objectMapper.writeValueAsString(tipsNode);
            } else if (tipsNode.isTextual()) {
                tipsJson = objectMapper.writeValueAsString(List.of(tipsNode.asText()));
            }

            InsightDTO insight = InsightDTO.builder()
                    .id(UUID.randomUUID().toString())
                    .insightType(node.path("insightType").asText("GENERAL"))
                    .title(node.path("title").asText("Insight"))
                    .recommendation(node.path("recommendation").asText(""))
                    .priority(node.path("priority").asText("MEDIUM"))
                    .category(node.path("category").asText("general"))
                    .tips(tipsJson)
                    .createdAt(LocalDateTime.now())
                    .build();
            insights.add(insight);

            // Save to database
            dsl.insertInto(AI_INSIGHTS)
                    .set(AI_INSIGHTS.ID, UUID.fromString(insight.getId()))
                    .set(AI_INSIGHTS.USER_ID, userId)
                    .set(AI_INSIGHTS.INSIGHT_TYPE, insight.getInsightType())
                    .set(AI_INSIGHTS.TITLE, insight.getTitle())
                    .set(AI_INSIGHTS.RECOMMENDATION, insight.getRecommendation())
                    .set(AI_INSIGHTS.PRIORITY, insight.getPriority())
                    .set(AI_INSIGHTS.CATEGORY, insight.getCategory())
                    .set(AI_INSIGHTS.CREATED_AT, insight.getCreatedAt())
                    .execute();
        }

        log.info("Generated {} AI insights for user {}", insights.size(), userId);
        return insights;
    }

    /**
     * Fallback: Rule-based insights when OpenRouter is unavailable.
     */
    private List<InsightDTO> generateRuleBasedInsights(UUID userId, BigDecimal totalWeight, long totalEntries,
                                                        BigDecimal recycledWeight, BigDecimal compostedWeight,
                                                        BigDecimal landfillWeight,
                                                        org.jooq.Result<? extends org.jooq.Record> categoryBreakdown,
                                                        org.jooq.Result<? extends com.ecotrack.jooq.tables.records.RecyclingGoalsRecord> goals) {
        List<InsightDTO> insights = new ArrayList<>();
        BigDecimal totalDiverted = recycledWeight.add(compostedWeight);
        BigDecimal diversionRate = totalWeight.compareTo(BigDecimal.ZERO) > 0
                ? totalDiverted.divide(totalWeight, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"))
                : BigDecimal.ZERO;

        if (totalEntries == 0) {
            insights.add(InsightDTO.builder()
                    .id(UUID.randomUUID().toString())
                    .insightType("SUMMARY")
                    .title("Start Tracking")
                    .recommendation("You haven't logged any waste yet. Start by logging your first item to see your environmental impact!")
                    .priority("HIGH")
                    .category("general")
                    .tips("Even small items add up — log everything from coffee cups to food scraps.")
                    .createdAt(LocalDateTime.now())
                    .build());
            return insights;
        }

        if (diversionRate.compareTo(new BigDecimal("50")) < 0) {
            insights.add(InsightDTO.builder()
                    .id(UUID.randomUUID().toString())
                    .insightType("RECYCLING_RATE")
                    .title("Low Diversion Rate")
                    .recommendation(String.format("Only %.0f%% of your waste is being recycled or composted. Try to increase this to at least 50%%.", diversionRate))
                    .priority("HIGH")
                    .category("general")
                    .tips("Start by separating recyclables from your general waste. Most households can divert 60-80%% of waste from landfill.")
                    .createdAt(LocalDateTime.now())
                    .build());
        } else {
            insights.add(InsightDTO.builder()
                    .id(UUID.randomUUID().toString())
                    .insightType("RECYCLING_RATE")
                    .title("Great Diversion Rate!")
                    .recommendation(String.format("You're diverting %.0f%% of waste from landfill. That's above average!", diversionRate))
                    .priority("LOW")
                    .category("general")
                    .tips("Look into composting if you aren't already — it can further reduce your landfill waste by 20-30%%.")
                    .createdAt(LocalDateTime.now())
                    .build());
        }

        if (landfillWeight.compareTo(new BigDecimal("5")) > 0) {
            insights.add(InsightDTO.builder()
                    .id(UUID.randomUUID().toString())
                    .insightType("LANDFILL_REDUCTION")
                    .title("High Landfill Waste")
                    .recommendation(String.format("You've sent %.1f kg to landfill. Look for recycling alternatives for your most common waste types.", landfillWeight))
                    .priority("MEDIUM")
                    .category("general")
                    .tips("Check your local recycling guidelines — many items people throw away can actually be recycled.")
                    .createdAt(LocalDateTime.now())
                    .build());
        }

        return insights;
    }

    /**
     * ACTUAL AI: Sends waste item name to OpenRouter for intelligent categorization.
     */
    public Map<String, Object> categorizeWaste(CategorizeRequest request) {
        if (openRouterApiKey != null && !openRouterApiKey.isBlank()) {
            try {
                return callOpenRouterForCategorization(request);
            } catch (Exception e) {
                log.warn("OpenRouter categorization failed, falling back to rule-based: {}", e.getMessage());
            }
        }
        return ruleBasedCategorize(request);
    }

    private Map<String, Object> callOpenRouterForCategorization(CategorizeRequest request) throws Exception {
        String prompt = String.format(
                "Categorize this waste item. Item name: \"%s\". Description: \"%s\". " +
                "Respond with ONLY a JSON object: {\"category\": \"one of: organic, plastic, paper, glass, metal, electronics, hazardous, mixed\", \"confidence\": 0.0-1.0, \"recyclable\": true/false, \"estimated_weight_kg\": 0.5, \"disposal_instructions\": \"brief instructions\", \"tips\": [\"tip1\", \"tip2\"]}",
                request.getItemName(),
                request.getDescription() != null ? request.getDescription() : ""
        );

        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", openRouterModel);
        requestBody.put("messages", List.of(
                Map.of("role", "system", "content", "You are a waste classification expert. Respond ONLY with valid JSON. No markdown, no explanations."),
                Map.of("role", "user", "content", prompt)
        ));
        requestBody.put("temperature", 0.1);
        requestBody.put("max_tokens", 300);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + openRouterApiKey);
        headers.set("HTTP-Referer", "http://localhost:3015");
        headers.set("X-Title", "EcoTrack AI Pro");

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
        ResponseEntity<String> response = restTemplate.exchange(
                openRouterBaseUrl + "/chat/completions",
                HttpMethod.POST,
                entity,
                String.class
        );

        if (response.getStatusCode() != HttpStatus.OK || response.getBody() == null) {
            throw new RuntimeException("OpenRouter returned " + response.getStatusCode());
        }

        JsonNode root = objectMapper.readTree(response.getBody());
        String content = root.path("choices").get(0).path("message").path("content").asText("");
        content = content.replaceAll("```json\\s*", "").replaceAll("```\\s*$", "").trim();

        JsonNode result = objectMapper.readTree(content);
        Map<String, Object> output = new LinkedHashMap<>();
        output.put("category", result.path("category").asText("mixed"));
        output.put("confidence", result.path("confidence").asDouble(0.5));
        output.put("recyclable", result.path("recyclable").asBoolean(false));
        output.put("estimated_weight_kg", result.path("estimated_weight_kg").asDouble(0.5));
        output.put("suggestedDisposalMethod", result.path("disposal_instructions").asText("Check local guidelines"));
        List<String> tips = new ArrayList<>();
        JsonNode tipsNode = result.path("tips");
        if (tipsNode.isArray()) {
            for (JsonNode tip : tipsNode) tips.add(tip.asText());
        }
        output.put("tips", tips);
        return output;
    }

    private Map<String, Object> ruleBasedCategorize(CategorizeRequest request) {
        String name = (request.getItemName() != null ? request.getItemName() : "").toLowerCase();
        String desc = (request.getDescription() != null ? request.getDescription() : "").toLowerCase();
        String text = name + " " + desc;

        String category;
        double confidence;
        String disposal;
        List<String> tips;

        if (text.matches(".*(banana|apple|orange|food|peel|core|leftover|egg|coffee|tea|compost|fruit|vegetable|leaf|grass|plant).*")) {
            category = "organic"; confidence = 0.85; disposal = "compost";
            tips = List.of("Start a home compost bin", "Use fruit scraps for garden mulch", "Consider vermicomposting");
        } else if (text.matches(".*(plastic|bottle|bag|wrapper|container|packaging|styrofoam|poly).*")) {
            category = "plastic"; confidence = 0.8; disposal = "recycle";
            tips = List.of("Rinse containers before recycling", "Remove labels when possible", "Check local recycling guidelines");
        } else if (text.matches(".*(paper|cardboard|box|newspaper|magazine|envelope|mail|document).*")) {
            category = "paper"; confidence = 0.85; disposal = "recycle";
            tips = List.of("Flatten cardboard boxes", "Remove plastic windows from envelopes", "Keep paper dry and clean");
        } else if (text.matches(".*(glass|jar|bottle|window|mirror).*")) {
            category = "glass"; confidence = 0.8; disposal = "recycle";
            tips = List.of("Rinse glass containers", "Remove metal lids", "Sort by color if required");
        } else if (text.matches(".*(metal|aluminum|can|tin|foil|steel|iron|copper).*")) {
            category = "metal"; confidence = 0.8; disposal = "recycle";
            tips = List.of("Rinse aluminum cans", "Flatten cans to save space", "Remove paper labels");
        } else if (text.matches(".*(electronic|phone|computer|battery|charger|cable|device|laptop|tv|monitor).*")) {
            category = "electronics"; confidence = 0.85; disposal = "special_recycling";
            tips = List.of("Back up data before disposal", "Remove batteries separately", "Find certified e-waste recyclers");
        } else {
            category = "general"; confidence = 0.3; disposal = "landfill";
            tips = List.of("Reduce consumption", "Reuse when possible", "Recycle properly");
        }

        return Map.of(
                "category", category,
                "confidence", confidence,
                "recyclable", !category.equals("general"),
                "estimated_weight_kg", 0.5,
                "suggestedDisposalMethod", disposal,
                "tips", tips
        );
    }

    public List<InsightDTO> getAllInsights() {
        UUID userId = getCurrentUserId();
        return dsl.selectFrom(AI_INSIGHTS)
                .where(AI_INSIGHTS.USER_ID.eq(userId))
                .orderBy(AI_INSIGHTS.CREATED_AT.desc())
                .fetch(result -> InsightDTO.builder()
                        .id(result.get(AI_INSIGHTS.ID).toString())
                        .insightType(result.get(AI_INSIGHTS.INSIGHT_TYPE))
                        .title(result.get(AI_INSIGHTS.TITLE))
                        .recommendation(result.get(AI_INSIGHTS.RECOMMENDATION))
                        .priority(result.get(AI_INSIGHTS.PRIORITY))
                        .category(result.get(AI_INSIGHTS.CATEGORY))
                        .createdAt(result.get(AI_INSIGHTS.CREATED_AT))
                        .build());
    }

    public List<InsightDTO> getRecentInsights(int limit) {
        UUID userId = getCurrentUserId();
        return dsl.selectFrom(AI_INSIGHTS)
                .where(AI_INSIGHTS.USER_ID.eq(userId))
                .orderBy(AI_INSIGHTS.CREATED_AT.desc())
                .limit(limit)
                .fetch(result -> InsightDTO.builder()
                        .id(result.get(AI_INSIGHTS.ID).toString())
                        .insightType(result.get(AI_INSIGHTS.INSIGHT_TYPE))
                        .title(result.get(AI_INSIGHTS.TITLE))
                        .recommendation(result.get(AI_INSIGHTS.RECOMMENDATION))
                        .priority(result.get(AI_INSIGHTS.PRIORITY))
                        .category(result.get(AI_INSIGHTS.CATEGORY))
                        .createdAt(result.get(AI_INSIGHTS.CREATED_AT))
                        .build());
    }
}
