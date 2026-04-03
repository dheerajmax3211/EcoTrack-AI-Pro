package com.ecotrack.service;

import com.ecotrack.model.dto.DashboardDTO;
import com.ecotrack.model.dto.DashboardDTO.ImpactSummaryDTO;
import com.ecotrack.model.dto.GoalDTO;
import com.ecotrack.model.dto.InsightDTO;
import com.ecotrack.model.dto.WasteStatsDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static com.ecotrack.jooq.tables.WasteEntries.WASTE_ENTRIES;
import static com.ecotrack.jooq.tables.WasteCategories.WASTE_CATEGORIES;
import static com.ecotrack.jooq.tables.EnvironmentalImpacts.ENVIRONMENTAL_IMPACTS;
import static com.ecotrack.jooq.tables.RecyclingGoals.RECYCLING_GOALS;
import static com.ecotrack.jooq.tables.AiInsights.AI_INSIGHTS;
import static com.ecotrack.jooq.tables.DailyStats.DAILY_STATS;
import static org.jooq.impl.DSL.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class DashboardService {

    private final DSLContext dsl;
    private final WasteService wasteService;
    private final GoalService goalService;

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

    public DashboardDTO getDashboard() {
        UUID userId = getCurrentUserId();

        WasteStatsDTO wasteSummary = wasteService.getStatsByCategory();
        ImpactSummaryDTO impactSummary = wasteService.getImpactSummary();
        List<GoalDTO> activeGoals = goalService.getGoals(true);
        Map<String, BigDecimal> wasteByCategory = wasteService.getWasteByCategory();
        List<InsightDTO> recentInsights = getRecentInsights();

        return DashboardDTO.builder()
                .wasteSummary(wasteSummary)
                .impactSummary(impactSummary)
                .activeGoals(activeGoals)
                .wasteByCategory(wasteByCategory)
                .recentInsights(recentInsights)
                .build();
    }

    public Map<String, Object> getAnalytics(String period) {
        UUID userId = getCurrentUserId();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startDate;

        switch (period != null ? period.toLowerCase() : "week") {
            case "month":
                startDate = now.minusMonths(1);
                break;
            case "year":
                startDate = now.minusYears(1);
                break;
            default:
                startDate = now.minusWeeks(1);
                break;
        }

        BigDecimal totalWeight = dsl.select(coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO))
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.CREATED_AT.ge(startDate)))
                .fetchOneInto(BigDecimal.class);

        Long totalEntries = (long) dsl.fetchCount(WASTE_ENTRIES,
                WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.CREATED_AT.ge(startDate)));

        BigDecimal co2Saved = dsl.select(coalesce(sum(ENVIRONMENTAL_IMPACTS.CO2_SAVED_KG), BigDecimal.ZERO))
                .from(ENVIRONMENTAL_IMPACTS)
                .join(WASTE_ENTRIES).on(ENVIRONMENTAL_IMPACTS.WASTE_ENTRY_ID.eq(WASTE_ENTRIES.ID))
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.CREATED_AT.ge(startDate)))
                .fetchOneInto(BigDecimal.class);

        BigDecimal recycledKg = dsl.select(coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO))
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.DISPOSAL_METHOD.in("recycle", "upcycle", "special_recycling", "scrap", "donate"))
                        .and(WASTE_ENTRIES.CREATED_AT.ge(startDate)))
                .fetchOneInto(BigDecimal.class);

        Long activeGoalsCount = (long) dsl.fetchCount(RECYCLING_GOALS,
                RECYCLING_GOALS.USER_ID.eq(userId)
                        .and(RECYCLING_GOALS.IS_ACTIVE.eq(true))
                        .and(RECYCLING_GOALS.IS_COMPLETED.eq(false)));

        Long completedGoalsCount = (long) dsl.fetchCount(RECYCLING_GOALS,
                RECYCLING_GOALS.USER_ID.eq(userId)
                        .and(RECYCLING_GOALS.IS_COMPLETED.eq(true))
                        .and(RECYCLING_GOALS.COMPLETED_AT.ge(startDate)));

        Map<String, Object> analytics = new LinkedHashMap<>();
        analytics.put("period", period != null ? period : "week");
        analytics.put("startDate", startDate);
        analytics.put("endDate", now);
        analytics.put("totalWeight", totalWeight);
        analytics.put("totalEntries", totalEntries);
        analytics.put("co2Saved", co2Saved);
        analytics.put("recycledKg", recycledKg);
        analytics.put("activeGoals", activeGoalsCount);
        analytics.put("completedGoals", completedGoalsCount);

        Map<String, BigDecimal> categoryBreakdown = dsl.select(
                        WASTE_CATEGORIES.NAME,
                        coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO)
                )
                .from(WASTE_ENTRIES)
                .leftJoin(WASTE_CATEGORIES).on(WASTE_ENTRIES.CATEGORY_ID.eq(WASTE_CATEGORIES.ID))
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.CREATED_AT.ge(startDate)))
                .groupBy(WASTE_CATEGORIES.NAME)
                .fetchMap(
                        r -> r.get(WASTE_CATEGORIES.NAME) != null ? r.get(WASTE_CATEGORIES.NAME) : "uncategorized",
                        r -> r.value2()
                );

        analytics.put("categoryBreakdown", categoryBreakdown);

        List<Map<String, Object>> dailyTrend = dsl.select(
                        DAILY_STATS.DATE,
                        DAILY_STATS.TOTAL_WEIGHT_KG,
                        DAILY_STATS.RECYCLED_KG,
                        DAILY_STATS.CO2_SAVED_KG
                )
                .from(DAILY_STATS)
                .where(DAILY_STATS.USER_ID.eq(userId)
                        .and(DAILY_STATS.DATE.ge(startDate.toLocalDate())))
                .orderBy(DAILY_STATS.DATE.asc())
                .fetch(result -> {
                    Map<String, Object> day = new LinkedHashMap<>();
                    day.put("date", result.get(DAILY_STATS.DATE));
                    day.put("weight", result.get(DAILY_STATS.TOTAL_WEIGHT_KG));
                    day.put("recycled", result.get(DAILY_STATS.RECYCLED_KG));
                    day.put("co2Saved", result.get(DAILY_STATS.CO2_SAVED_KG));
                    return day;
                });

        analytics.put("dailyTrend", dailyTrend);

        return analytics;
    }

    public ImpactSummaryDTO getImpactSummary() {
        return wasteService.getImpactSummary();
    }

    private List<InsightDTO> getRecentInsights() {
        UUID userId = getCurrentUserId();

        return dsl.selectFrom(AI_INSIGHTS)
                .where(AI_INSIGHTS.USER_ID.eq(userId))
                .orderBy(AI_INSIGHTS.CREATED_AT.desc())
                .limit(5)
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
