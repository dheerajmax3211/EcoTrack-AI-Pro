package com.ecotrack.service;

import com.ecotrack.event.WasteLoggedEvent;
import com.ecotrack.model.dto.*;
import com.ecotrack.model.dto.DashboardDTO.ImpactSummaryDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

import static com.ecotrack.jooq.tables.WasteEntries.WASTE_ENTRIES;
import static com.ecotrack.jooq.tables.WasteCategories.WASTE_CATEGORIES;
import static com.ecotrack.jooq.tables.EnvironmentalImpacts.ENVIRONMENTAL_IMPACTS;
import static com.ecotrack.jooq.tables.RecyclingGoals.RECYCLING_GOALS;
import static com.ecotrack.jooq.tables.AiInsights.AI_INSIGHTS;
import static org.jooq.impl.DSL.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class WasteService {

    private final DSLContext dsl;
    private final ApplicationEventPublisher eventPublisher;

    private static final Map<String, BigDecimal> CO2_FACTORS = Map.of(
            "recycle", new BigDecimal("1.5"),
            "compost", new BigDecimal("0.8"),
            "upcycle", new BigDecimal("1.2"),
            "landfill", new BigDecimal("0.0"),
            "special_recycling", new BigDecimal("2.0"),
            "donate", new BigDecimal("1.0"),
            "scrap", new BigDecimal("1.3"),
            "anaerobic_digestion", new BigDecimal("1.1")
    );

    private static final Map<String, BigDecimal> ENERGY_FACTORS = Map.of(
            "recycle", new BigDecimal("3.5"),
            "compost", new BigDecimal("0.5"),
            "upcycle", new BigDecimal("2.0"),
            "landfill", new BigDecimal("0.0"),
            "special_recycling", new BigDecimal("5.0"),
            "donate", new BigDecimal("2.5"),
            "scrap", new BigDecimal("4.0"),
            "anaerobic_digestion", new BigDecimal("1.5")
    );

    private UUID getCurrentUserId() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        var user = dsl.selectFrom(com.ecotrack.jooq.tables.Users.USERS)
                .where(com.ecotrack.jooq.tables.Users.USERS.USERNAME.eq(username))
                .fetchOne();
        if (user == null) {
            throw new RuntimeException("User not found: " + username);
        }
        return user.getId();
    }

    public PaginatedResponse<WasteEntryDTO> getEntries(
            int page, int size, String sortBy, String category,
            String disposalMethod, LocalDateTime dateFrom, LocalDateTime dateTo) {
        UUID userId = getCurrentUserId();

        Condition baseCondition = WASTE_ENTRIES.USER_ID.eq(userId)
                .and(WASTE_ENTRIES.DELETED_AT.isNull());

        if (category != null && !category.isBlank()) {
            baseCondition = baseCondition.and(WASTE_CATEGORIES.NAME.eq(category.toLowerCase()));
        }
        if (disposalMethod != null && !disposalMethod.isBlank()) {
            baseCondition = baseCondition.and(WASTE_ENTRIES.DISPOSAL_METHOD.eq(disposalMethod.toLowerCase()));
        }
        if (dateFrom != null) {
            baseCondition = baseCondition.and(WASTE_ENTRIES.CREATED_AT.ge(dateFrom));
        }
        if (dateTo != null) {
            baseCondition = baseCondition.and(WASTE_ENTRIES.CREATED_AT.le(dateTo));
        }

        int total = dsl.fetchCount(
                dsl.select()
                        .from(WASTE_ENTRIES)
                        .leftJoin(WASTE_CATEGORIES).on(WASTE_ENTRIES.CATEGORY_ID.eq(WASTE_CATEGORIES.ID))
                        .where(baseCondition)
        );

        TableField<?, ?> sortField = getSortField(sortBy);
        boolean isDesc = sortBy != null && sortBy.startsWith("-");
        SortOrder order = isDesc ? SortOrder.DESC : SortOrder.ASC;
        String actualSort = sortBy != null ? sortBy.replace("-", "") : "created_at";

        List<WasteEntryDTO> content = dsl.select(
                        WASTE_ENTRIES.ID,
                        WASTE_ENTRIES.NAME,
                        WASTE_CATEGORIES.NAME.as("category_name"),
                        WASTE_ENTRIES.WEIGHT_KG,
                        WASTE_ENTRIES.QUANTITY,
                        WASTE_ENTRIES.DISPOSAL_METHOD,
                        WASTE_ENTRIES.LOCATION,
                        WASTE_ENTRIES.NOTES,
                        WASTE_ENTRIES.AI_CONFIDENCE,
                        WASTE_ENTRIES.AI_SUGGESTED_CATEGORY,
                        WASTE_ENTRIES.CREATED_AT,
                        WASTE_ENTRIES.UPDATED_AT
                )
                .from(WASTE_ENTRIES)
                .leftJoin(WASTE_CATEGORIES).on(WASTE_ENTRIES.CATEGORY_ID.eq(WASTE_CATEGORIES.ID))
                .where(baseCondition)
                .orderBy(field(name(actualSort)).sort(order))
                .limit(size)
                .offset((long) page * size)
                .fetch(result -> WasteEntryDTO.builder()
                        .id(result.get(WASTE_ENTRIES.ID).toString())
                        .name(result.get(WASTE_ENTRIES.NAME))
                        .category(result.get("category_name", String.class))
                        .weightKg(result.get(WASTE_ENTRIES.WEIGHT_KG))
                        .quantity(result.get(WASTE_ENTRIES.QUANTITY))
                        .disposalMethod(result.get(WASTE_ENTRIES.DISPOSAL_METHOD))
                        .location(result.get(WASTE_ENTRIES.LOCATION))
                        .notes(result.get(WASTE_ENTRIES.NOTES))
                        .aiConfidence(result.get(WASTE_ENTRIES.AI_CONFIDENCE))
                        .aiSuggestedCategory(result.get(WASTE_ENTRIES.AI_SUGGESTED_CATEGORY))
                        .createdAt(result.get(WASTE_ENTRIES.CREATED_AT))
                        .updatedAt(result.get(WASTE_ENTRIES.UPDATED_AT))
                        .build());

        int totalPages = (int) Math.ceil((double) total / size);

        return PaginatedResponse.<WasteEntryDTO>builder()
                .content(content)
                .totalElements(total)
                .totalPages(totalPages)
                .currentPage(page)
                .pageSize(size)
                .build();
    }

    public WasteEntryDTO getEntryById(String id) {
        UUID userId = getCurrentUserId();
        UUID entryId = UUID.fromString(id);

        var result = dsl.select(
                        WASTE_ENTRIES.ID,
                        WASTE_ENTRIES.NAME,
                        WASTE_CATEGORIES.NAME.as("category_name"),
                        WASTE_ENTRIES.WEIGHT_KG,
                        WASTE_ENTRIES.QUANTITY,
                        WASTE_ENTRIES.DISPOSAL_METHOD,
                        WASTE_ENTRIES.LOCATION,
                        WASTE_ENTRIES.NOTES,
                        WASTE_ENTRIES.AI_CONFIDENCE,
                        WASTE_ENTRIES.AI_SUGGESTED_CATEGORY,
                        WASTE_ENTRIES.CREATED_AT,
                        WASTE_ENTRIES.UPDATED_AT
                )
                .from(WASTE_ENTRIES)
                .leftJoin(WASTE_CATEGORIES).on(WASTE_ENTRIES.CATEGORY_ID.eq(WASTE_CATEGORIES.ID))
                .where(WASTE_ENTRIES.ID.eq(entryId)
                        .and(WASTE_ENTRIES.USER_ID.eq(userId))
                        .and(WASTE_ENTRIES.DELETED_AT.isNull()))
                .fetchOne();

        if (result == null) {
            throw new RuntimeException("Waste entry not found: " + id);
        }

        return WasteEntryDTO.builder()
                .id(result.get(WASTE_ENTRIES.ID).toString())
                .name(result.get(WASTE_ENTRIES.NAME))
                .category(result.get("category_name", String.class))
                .weightKg(result.get(WASTE_ENTRIES.WEIGHT_KG))
                .quantity(result.get(WASTE_ENTRIES.QUANTITY))
                .disposalMethod(result.get(WASTE_ENTRIES.DISPOSAL_METHOD))
                .location(result.get(WASTE_ENTRIES.LOCATION))
                .notes(result.get(WASTE_ENTRIES.NOTES))
                .aiConfidence(result.get(WASTE_ENTRIES.AI_CONFIDENCE))
                .aiSuggestedCategory(result.get(WASTE_ENTRIES.AI_SUGGESTED_CATEGORY))
                .createdAt(result.get(WASTE_ENTRIES.CREATED_AT))
                .updatedAt(result.get(WASTE_ENTRIES.UPDATED_AT))
                .build();
    }

    @Transactional
    public WasteEntryDTO createEntry(WasteEntryRequest request) {
        UUID userId = getCurrentUserId();
        UUID entryId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        Integer categoryId = null;
        if (request.getCategory() != null && !request.getCategory().isBlank()) {
            var cat = dsl.selectFrom(WASTE_CATEGORIES)
                    .where(WASTE_CATEGORIES.NAME.eq(request.getCategory().toLowerCase()))
                    .fetchOne();
            if (cat != null) {
                categoryId = cat.getId();
            }
        }

        dsl.insertInto(WASTE_ENTRIES)
                .set(WASTE_ENTRIES.ID, entryId)
                .set(WASTE_ENTRIES.USER_ID, userId)
                .set(WASTE_ENTRIES.CATEGORY_ID, categoryId)
                .set(WASTE_ENTRIES.NAME, request.getName())
                .set(WASTE_ENTRIES.WEIGHT_KG, request.getWeightKg())
                .set(WASTE_ENTRIES.QUANTITY, request.getQuantity() != null ? request.getQuantity() : 1)
                .set(WASTE_ENTRIES.DISPOSAL_METHOD, request.getDisposalMethod().toLowerCase())
                .set(WASTE_ENTRIES.LOCATION, request.getLocation())
                .set(WASTE_ENTRIES.NOTES, request.getNotes())
                .set(WASTE_ENTRIES.CREATED_AT, now)
                .set(WASTE_ENTRIES.UPDATED_AT, now)
                .execute();

        calculateAndSaveEnvironmentalImpact(entryId, userId, request);

        eventPublisher.publishEvent(new WasteLoggedEvent(
                this, entryId, userId, request.getCategory(), request.getWeightKg(), request.getDisposalMethod()));

        log.info("Created waste entry {} for user {}", entryId, userId);
        return getEntryById(entryId.toString());
    }

    @Transactional
    public WasteEntryDTO updateEntry(String id, WasteEntryRequest request) {
        UUID userId = getCurrentUserId();
        UUID entryId = UUID.fromString(id);

        var existing = dsl.selectFrom(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.ID.eq(entryId)
                        .and(WASTE_ENTRIES.USER_ID.eq(userId))
                        .and(WASTE_ENTRIES.DELETED_AT.isNull()))
                .fetchOne();

        if (existing == null) {
            throw new RuntimeException("Waste entry not found: " + id);
        }

        Integer categoryId = existing.getCategoryId();
        if (request.getCategory() != null && !request.getCategory().isBlank()) {
            var cat = dsl.selectFrom(WASTE_CATEGORIES)
                    .where(WASTE_CATEGORIES.NAME.eq(request.getCategory().toLowerCase()))
                    .fetchOne();
            if (cat != null) {
                categoryId = cat.getId();
            }
        }

        dsl.update(WASTE_ENTRIES)
                .set(WASTE_ENTRIES.NAME, request.getName())
                .set(WASTE_ENTRIES.CATEGORY_ID, categoryId)
                .set(WASTE_ENTRIES.WEIGHT_KG, request.getWeightKg())
                .set(WASTE_ENTRIES.QUANTITY, request.getQuantity() != null ? request.getQuantity() : existing.getQuantity())
                .set(WASTE_ENTRIES.DISPOSAL_METHOD, request.getDisposalMethod().toLowerCase())
                .set(WASTE_ENTRIES.LOCATION, request.getLocation())
                .set(WASTE_ENTRIES.NOTES, request.getNotes())
                .set(WASTE_ENTRIES.UPDATED_AT, LocalDateTime.now())
                .where(WASTE_ENTRIES.ID.eq(entryId))
                .execute();

        log.info("Updated waste entry {} for user {}", entryId, userId);
        return getEntryById(entryId.toString());
    }

    @Transactional
    public void deleteEntry(String id) {
        UUID userId = getCurrentUserId();
        UUID entryId = UUID.fromString(id);

        var existing = dsl.selectFrom(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.ID.eq(entryId)
                        .and(WASTE_ENTRIES.USER_ID.eq(userId))
                        .and(WASTE_ENTRIES.DELETED_AT.isNull()))
                .fetchOne();

        if (existing == null) {
            throw new RuntimeException("Waste entry not found: " + id);
        }

        // Delete environmental impact records for this entry
        dsl.deleteFrom(ENVIRONMENTAL_IMPACTS)
                .where(ENVIRONMENTAL_IMPACTS.WASTE_ENTRY_ID.eq(entryId))
                .execute();

        int updated = dsl.update(WASTE_ENTRIES)
                .set(WASTE_ENTRIES.DELETED_AT, LocalDateTime.now())
                .set(WASTE_ENTRIES.UPDATED_AT, LocalDateTime.now())
                .where(WASTE_ENTRIES.ID.eq(entryId)
                        .and(WASTE_ENTRIES.USER_ID.eq(userId))
                        .and(WASTE_ENTRIES.DELETED_AT.isNull()))
                .execute();

        if (updated == 0) {
            throw new RuntimeException("Waste entry not found: " + id);
        }

        log.info("Soft deleted waste entry {} and its environmental impact for user {}", entryId, userId);
    }

    public List<WasteEntryDTO> getEntriesByCategory(String category) {
        UUID userId = getCurrentUserId();

        return dsl.select(
                        WASTE_ENTRIES.ID,
                        WASTE_ENTRIES.NAME,
                        WASTE_CATEGORIES.NAME.as("category_name"),
                        WASTE_ENTRIES.WEIGHT_KG,
                        WASTE_ENTRIES.QUANTITY,
                        WASTE_ENTRIES.DISPOSAL_METHOD,
                        WASTE_ENTRIES.LOCATION,
                        WASTE_ENTRIES.NOTES,
                        WASTE_ENTRIES.AI_CONFIDENCE,
                        WASTE_ENTRIES.AI_SUGGESTED_CATEGORY,
                        WASTE_ENTRIES.CREATED_AT,
                        WASTE_ENTRIES.UPDATED_AT
                )
                .from(WASTE_ENTRIES)
                .leftJoin(WASTE_CATEGORIES).on(WASTE_ENTRIES.CATEGORY_ID.eq(WASTE_CATEGORIES.ID))
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_CATEGORIES.NAME.eq(category.toLowerCase()))
                        .and(WASTE_ENTRIES.DELETED_AT.isNull()))
                .orderBy(WASTE_ENTRIES.CREATED_AT.desc())
                .fetch(result -> WasteEntryDTO.builder()
                        .id(result.get(WASTE_ENTRIES.ID).toString())
                        .name(result.get(WASTE_ENTRIES.NAME))
                        .category(result.get("category_name", String.class))
                        .weightKg(result.get(WASTE_ENTRIES.WEIGHT_KG))
                        .quantity(result.get(WASTE_ENTRIES.QUANTITY))
                        .disposalMethod(result.get(WASTE_ENTRIES.DISPOSAL_METHOD))
                        .location(result.get(WASTE_ENTRIES.LOCATION))
                        .notes(result.get(WASTE_ENTRIES.NOTES))
                        .aiConfidence(result.get(WASTE_ENTRIES.AI_CONFIDENCE))
                        .aiSuggestedCategory(result.get(WASTE_ENTRIES.AI_SUGGESTED_CATEGORY))
                        .createdAt(result.get(WASTE_ENTRIES.CREATED_AT))
                        .updatedAt(result.get(WASTE_ENTRIES.UPDATED_AT))
                        .build());
    }

    public WasteStatsDTO getStatsByCategory() {
        UUID userId = getCurrentUserId();

        BigDecimal totalWeight = dsl.select(coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO))
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull()))
                .fetchOneInto(BigDecimal.class);

        BigDecimal recycledKg = dsl.select(coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO))
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.DISPOSAL_METHOD.in("recycle", "upcycle", "special_recycling", "scrap", "donate")))
                .fetchOneInto(BigDecimal.class);

        BigDecimal compostedKg = dsl.select(coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO))
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.DISPOSAL_METHOD.in("compost", "anaerobic_digestion")))
                .fetchOneInto(BigDecimal.class);

        BigDecimal landfillKg = dsl.select(coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO))
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.DISPOSAL_METHOD.eq("landfill")))
                .fetchOneInto(BigDecimal.class);

        Long totalEntries = (long) dsl.fetchCount(WASTE_ENTRIES,
                WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull()));

        BigDecimal co2Saved = dsl.select(coalesce(sum(ENVIRONMENTAL_IMPACTS.CO2_SAVED_KG), BigDecimal.ZERO))
                .from(ENVIRONMENTAL_IMPACTS)
                .where(ENVIRONMENTAL_IMPACTS.USER_ID.eq(userId))
                .fetchOneInto(BigDecimal.class);

        return WasteStatsDTO.builder()
                .totalWeightKg(totalWeight)
                .recycledKg(recycledKg)
                .compostedKg(compostedKg)
                .landfillKg(landfillKg)
                .totalEntries(totalEntries)
                .co2SavedKg(co2Saved)
                .build();
    }

    public WasteStatsDTO getTotalStats() {
        return getStatsByCategory();
    }

    public Map<String, Object> getTrends(String period) {
        UUID userId = getCurrentUserId();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startDate;

        String dateFormat;
        switch (period != null ? period.toLowerCase() : "daily") {
            case "weekly":
                startDate = now.minusWeeks(12);
                dateFormat = "IYYY-IW";
                break;
            case "monthly":
                startDate = now.minusMonths(12);
                dateFormat = "YYYY-MM";
                break;
            default:
                startDate = now.minusDays(30);
                dateFormat = "YYYY-MM-DD";
                break;
        }

        var results = dsl.select(
                        field("to_char({0}, {1})", String.class, WASTE_ENTRIES.CREATED_AT, val(dateFormat)).as("period"),
                        coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO).as("total_weight"),
                        count().as("entry_count")
                )
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.CREATED_AT.ge(startDate)))
                .groupBy(field("to_char({0}, {1})", WASTE_ENTRIES.CREATED_AT, val(dateFormat)))
                .orderBy(field("to_char({0}, {1})", WASTE_ENTRIES.CREATED_AT, val(dateFormat)).asc())
                .fetch();

        List<Map<String, Object>> trendData = results.stream()
                .map(r -> {
                    Map<String, Object> map = new LinkedHashMap<>();
                    map.put("period", r.get("period", String.class));
                    map.put("totalWeight", r.get("total_weight", BigDecimal.class));
                    map.put("entryCount", r.get("entry_count", Integer.class));
                    return map;
                })
                .collect(Collectors.toList());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("period", period != null ? period : "daily");
        response.put("startDate", startDate);
        response.put("endDate", now);
        response.put("data", trendData);
        return response;
    }

    private void calculateAndSaveEnvironmentalImpact(UUID entryId, UUID userId, WasteEntryRequest request) {
        BigDecimal weight = request.getWeightKg();
        String disposalMethod = request.getDisposalMethod().toLowerCase();

        BigDecimal co2Factor = CO2_FACTORS.getOrDefault(disposalMethod, BigDecimal.ZERO);
        BigDecimal energyFactor = ENERGY_FACTORS.getOrDefault(disposalMethod, BigDecimal.ZERO);

        BigDecimal co2Saved = weight.multiply(co2Factor);
        BigDecimal energySaved = weight.multiply(energyFactor);
        BigDecimal treesEquivalent = weight.multiply(new BigDecimal("0.02"));
        BigDecimal waterSaved = weight.multiply(new BigDecimal("5.0"));
        BigDecimal landfillDiverted = "landfill".equals(disposalMethod) ? BigDecimal.ZERO : weight;

        dsl.insertInto(ENVIRONMENTAL_IMPACTS)
                .set(ENVIRONMENTAL_IMPACTS.ID, UUID.randomUUID())
                .set(ENVIRONMENTAL_IMPACTS.WASTE_ENTRY_ID, entryId)
                .set(ENVIRONMENTAL_IMPACTS.USER_ID, userId)
                .set(ENVIRONMENTAL_IMPACTS.CO2_SAVED_KG, co2Saved)
                .set(ENVIRONMENTAL_IMPACTS.ENERGY_SAVED_KWH, energySaved)
                .set(ENVIRONMENTAL_IMPACTS.TREES_EQUIVALENT, treesEquivalent)
                .set(ENVIRONMENTAL_IMPACTS.WATER_SAVED_LITERS, waterSaved)
                .set(ENVIRONMENTAL_IMPACTS.LANDFILL_DIVERTED_KG, landfillDiverted)
                .set(ENVIRONMENTAL_IMPACTS.CALCULATED_AT, LocalDateTime.now())
                .execute();

        log.debug("Calculated environmental impact for entry {}: CO2={}kg, Energy={}kWh",
                entryId, co2Saved, energySaved);
    }

    public Map<String, BigDecimal> getWasteByCategory() {
        UUID userId = getCurrentUserId();

        return dsl.select(
                        WASTE_CATEGORIES.NAME,
                        coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO).as("total_weight")
                )
                .from(WASTE_ENTRIES)
                .leftJoin(WASTE_CATEGORIES).on(WASTE_ENTRIES.CATEGORY_ID.eq(WASTE_CATEGORIES.ID))
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull()))
                .groupBy(WASTE_CATEGORIES.NAME)
                .fetchMap(
                        r -> r.get(WASTE_CATEGORIES.NAME) != null ? r.get(WASTE_CATEGORIES.NAME) : "uncategorized",
                        r -> r.get("total_weight", BigDecimal.class)
                );
    }

    public ImpactSummaryDTO getImpactSummary() {
        UUID userId = getCurrentUserId();

        var result = dsl.select(
                        coalesce(sum(ENVIRONMENTAL_IMPACTS.CO2_SAVED_KG), BigDecimal.ZERO),
                        coalesce(sum(ENVIRONMENTAL_IMPACTS.ENERGY_SAVED_KWH), BigDecimal.ZERO),
                        coalesce(sum(ENVIRONMENTAL_IMPACTS.TREES_EQUIVALENT), BigDecimal.ZERO),
                        coalesce(sum(ENVIRONMENTAL_IMPACTS.WATER_SAVED_LITERS), BigDecimal.ZERO),
                        coalesce(sum(ENVIRONMENTAL_IMPACTS.LANDFILL_DIVERTED_KG), BigDecimal.ZERO)
                )
                .from(ENVIRONMENTAL_IMPACTS)
                .join(WASTE_ENTRIES).on(ENVIRONMENTAL_IMPACTS.WASTE_ENTRY_ID.eq(WASTE_ENTRIES.ID))
                .where(ENVIRONMENTAL_IMPACTS.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull()))
                .fetchOne();

        return ImpactSummaryDTO.builder()
                .co2SavedKg(result.value1())
                .energySavedKwh(result.value2())
                .treesEquivalent(result.value3())
                .waterSavedLiters(result.value4())
                .landfillDivertedKg(result.value5())
                .build();
    }

    private TableField<?, ?> getSortField(String sortBy) {
        if (sortBy == null) return WASTE_ENTRIES.CREATED_AT;
        String field = sortBy.replace("-", "").toLowerCase();
        switch (field) {
            case "name": return WASTE_ENTRIES.NAME;
            case "weight": return WASTE_ENTRIES.WEIGHT_KG;
            case "createdat": return WASTE_ENTRIES.CREATED_AT;
            case "updatedat": return WASTE_ENTRIES.UPDATED_AT;
            default: return WASTE_ENTRIES.CREATED_AT;
        }
    }
}
