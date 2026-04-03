package com.ecotrack.service;

import com.ecotrack.model.dto.AnalyticsDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.ecotrack.jooq.tables.WasteEntries.WASTE_ENTRIES;
import static com.ecotrack.jooq.tables.WasteCategories.WASTE_CATEGORIES;
import static com.ecotrack.jooq.tables.EnvironmentalImpacts.ENVIRONMENTAL_IMPACTS;
import static org.jooq.impl.DSL.*;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AnalyticsService {

    private final DSLContext dsl;

    private static final Map<String, Double> EMISSION_FACTORS = Map.of(
            "organic", 0.5,
            "plastic", 6.0,
            "paper", 3.5,
            "glass", 0.5,
            "metal", 8.0,
            "electronics", 15.0,
            "general", 2.0
    );

    private static final Map<String, Double> AVOIDED_FACTORS = Map.of(
            "organic", 0.3,
            "plastic", 1.5,
            "paper", 0.9,
            "glass", 0.3,
            "metal", 4.0,
            "electronics", 7.5
    );

    private static final Set<String> RECYCLE_METHODS = Set.of("recycle", "upcycle", "special_recycling", "scrap", "donate");
    private static final Set<String> COMPOST_METHODS = Set.of("compost", "anaerobic_digestion");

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

    public AnalyticsDTO getFullAnalytics() {
        UUID userId = getCurrentUserId();

        AnalyticsDTO.CarbonFootprintDTO carbonFootprint = calculateCarbonFootprint(userId);
        AnalyticsDTO.PredictionDTO prediction = calculatePredictions(userId, 30);
        AnalyticsDTO.CategoryBreakdownDTO categoryBreakdown = calculateCategoryBreakdown(userId);
        AnalyticsDTO.DisposalEffectivenessDTO disposalEffectiveness = calculateDisposalEffectiveness(userId);
        AnalyticsDTO.AnomalyDTO anomalies = detectAnomalies(userId);
        AnalyticsDTO.TrendDTO trend = calculateTrend(userId, 90);

        return AnalyticsDTO.builder()
                .carbonFootprint(carbonFootprint)
                .prediction(prediction)
                .categoryBreakdown(categoryBreakdown)
                .disposalEffectiveness(disposalEffectiveness)
                .anomalies(anomalies)
                .trend(trend)
                .build();
    }

    public AnalyticsDTO.CarbonFootprintDTO getCarbonFootprint() {
        return calculateCarbonFootprint(getCurrentUserId());
    }

    public AnalyticsDTO.PredictionDTO getPredictions(int days) {
        return calculatePredictions(getCurrentUserId(), days);
    }

    public AnalyticsDTO.AnomalyDTO getAnomalies() {
        return detectAnomalies(getCurrentUserId());
    }

    public AnalyticsDTO.TrendDTO getTrends() {
        return calculateTrend(getCurrentUserId(), 90);
    }

    private AnalyticsDTO.CarbonFootprintDTO calculateCarbonFootprint(UUID userId) {
        LocalDateTime now = LocalDateTime.now();

        var entries = dsl.select(
                        WASTE_ENTRIES.WEIGHT_KG,
                        WASTE_CATEGORIES.NAME.as("category_name"),
                        WASTE_ENTRIES.DISPOSAL_METHOD,
                        WASTE_ENTRIES.CREATED_AT
                )
                .from(WASTE_ENTRIES)
                .leftJoin(WASTE_CATEGORIES).on(WASTE_ENTRIES.CATEGORY_ID.eq(WASTE_CATEGORIES.ID))
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull()))
                .fetch();

        double totalEmissions = 0.0;
        double avoidedEmissions = 0.0;
        Map<String, Double> emissionsByCategory = new LinkedHashMap<>();

        for (Record r : entries) {
            double weight = r.get(WASTE_ENTRIES.WEIGHT_KG).doubleValue();
            String category = r.get("category_name", String.class);
            String disposalMethod = r.get(WASTE_ENTRIES.DISPOSAL_METHOD);

            if (category == null) category = "general";
            String catKey = category.toLowerCase();

            double emissionFactor = EMISSION_FACTORS.getOrDefault(catKey, 2.0);
            double emission = weight * emissionFactor;
            totalEmissions += emission;

            emissionsByCategory.merge(catKey, emission, Double::sum);

            boolean isEcoFriendly = RECYCLE_METHODS.contains(disposalMethod)
                    || COMPOST_METHODS.contains(disposalMethod);

            if (isEcoFriendly) {
                double avoidedFactor = AVOIDED_FACTORS.getOrDefault(catKey, 0.0);
                avoidedEmissions += weight * avoidedFactor;
            }
        }

        double netEmissions = totalEmissions - avoidedEmissions;
        double treesEquivalent = netEmissions / 21.77;
        double carMilesEquivalent = netEmissions / 0.404;
        double flightsEquivalent = netEmissions / 90.0;

        List<AnalyticsDTO.MonthlyEmission> monthlyTrend = calculateMonthlyTrend(userId, now);

        return AnalyticsDTO.CarbonFootprintDTO.builder()
                .totalEmissionsKg(round(totalEmissions, 2))
                .avoidedEmissionsKg(round(avoidedEmissions, 2))
                .netEmissionsKg(round(netEmissions, 2))
                .treesEquivalent(round(treesEquivalent, 2))
                .carMilesEquivalent(round(carMilesEquivalent, 2))
                .flightsEquivalent(round(flightsEquivalent, 4))
                .emissionsByCategory(emissionsByCategory)
                .monthlyTrend(monthlyTrend)
                .build();
    }

    private List<AnalyticsDTO.MonthlyEmission> calculateMonthlyTrend(UUID userId, LocalDateTime now) {
        DateTimeFormatter monthFmt = DateTimeFormatter.ofPattern("yyyy-MM");

        return IntStream.rangeClosed(0, 11)
                .mapToObj(i -> now.minusMonths(11 - i))
                .map(month -> {
                    LocalDate start = month.withDayOfMonth(1).toLocalDate();
                    LocalDate end = month.withDayOfMonth(month.toLocalDate().lengthOfMonth()).toLocalDate();

                    var monthEntries = dsl.select(
                                    WASTE_ENTRIES.WEIGHT_KG,
                                    WASTE_CATEGORIES.NAME.as("category_name"),
                                    WASTE_ENTRIES.DISPOSAL_METHOD
                            )
                            .from(WASTE_ENTRIES)
                            .leftJoin(WASTE_CATEGORIES).on(WASTE_ENTRIES.CATEGORY_ID.eq(WASTE_CATEGORIES.ID))
                            .where(WASTE_ENTRIES.USER_ID.eq(userId)
                                    .and(WASTE_ENTRIES.DELETED_AT.isNull())
                                    .and(WASTE_ENTRIES.CREATED_AT.between(start.atStartOfDay(), end.plusDays(1).atStartOfDay())))
                            .fetch();

                    double emissions = 0.0;
                    double avoided = 0.0;

                    for (Record r : monthEntries) {
                        double weight = r.get(WASTE_ENTRIES.WEIGHT_KG).doubleValue();
                        String category = r.get("category_name", String.class);
                        String disposalMethod = r.get(WASTE_ENTRIES.DISPOSAL_METHOD);

                        if (category == null) category = "general";
                        double emissionFactor = EMISSION_FACTORS.getOrDefault(category.toLowerCase(), 2.0);
                        emissions += weight * emissionFactor;

                        boolean isEcoFriendly = RECYCLE_METHODS.contains(disposalMethod)
                                || COMPOST_METHODS.contains(disposalMethod);
                        if (isEcoFriendly) {
                            double avoidedFactor = AVOIDED_FACTORS.getOrDefault(category.toLowerCase(), 0.0);
                            avoided += weight * avoidedFactor;
                        }
                    }

                    return AnalyticsDTO.MonthlyEmission.builder()
                            .month(month.format(monthFmt))
                            .emissions(round(emissions, 2))
                            .avoided(round(avoided, 2))
                            .build();
                })
                .collect(Collectors.toList());
    }

    private AnalyticsDTO.PredictionDTO calculatePredictions(UUID userId, int days) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startDate = now.minusDays(90);

        var dailyData = dsl.select(
                        WASTE_ENTRIES.CREATED_AT,
                        WASTE_ENTRIES.WEIGHT_KG
                )
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.CREATED_AT.ge(startDate)))
                .orderBy(WASTE_ENTRIES.CREATED_AT.asc())
                .fetch();

        Map<LocalDate, Double> dailyTotals = new LinkedHashMap<>();
        for (Record r : dailyData) {
            LocalDate date = r.get(WASTE_ENTRIES.CREATED_AT).toLocalDate();
            double weight = r.get(WASTE_ENTRIES.WEIGHT_KG).doubleValue();
            dailyTotals.merge(date, weight, Double::sum);
        }

        if (dailyTotals.size() < 2) {
            return AnalyticsDTO.PredictionDTO.builder()
                    .next30Days(Collections.emptyList())
                    .predictedTotalKg(0.0)
                    .confidenceLevel(0.0)
                    .trendDirection("insufficient_data")
                    .build();
        }

        List<Double> xValues = new ArrayList<>();
        List<Double> yValues = new ArrayList<>();
        int dayIndex = 0;

        LocalDate firstDate = dailyTotals.keySet().iterator().next();
        for (Map.Entry<LocalDate, Double> entry : dailyTotals.entrySet()) {
            xValues.add((double) java.time.temporal.ChronoUnit.DAYS.between(firstDate, entry.getKey()));
            yValues.add(entry.getValue());
            dayIndex++;
        }

        LinearRegressionResult regression = linearRegression(xValues, yValues);

        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        List<AnalyticsDTO.PredictedValue> predictions = new ArrayList<>();
        double predictedTotal = 0.0;

        double stdDev = calculateStdDev(yValues);
        double lastX = xValues.get(xValues.size() - 1);

        for (int i = 1; i <= days; i++) {
            double futureX = lastX + i;
            double predicted = regression.slope * futureX + regression.intercept;
            predicted = Math.max(0, predicted);

            double marginOfError = stdDev * (1.0 + (i / 30.0));
            double lowerBound = Math.max(0, predicted - marginOfError);
            double upperBound = predicted + marginOfError;

            LocalDate predictedDate = now.toLocalDate().plusDays(i);
            predictedTotal += predicted;

            predictions.add(AnalyticsDTO.PredictedValue.builder()
                    .date(predictedDate.format(dateFmt))
                    .predictedKg(round(predicted, 2))
                    .lowerBound(round(lowerBound, 2))
                    .upperBound(round(upperBound, 2))
                    .build());
        }

        String trendDirection;
        if (regression.slope > 0.01) {
            trendDirection = "increasing";
        } else if (regression.slope < -0.01) {
            trendDirection = "decreasing";
        } else {
            trendDirection = "stable";
        }

        double confidenceLevel = Math.max(0, Math.min(100, regression.rSquared * 100));

        return AnalyticsDTO.PredictionDTO.builder()
                .next30Days(predictions)
                .predictedTotalKg(round(predictedTotal, 2))
                .confidenceLevel(round(confidenceLevel, 1))
                .trendDirection(trendDirection)
                .build();
    }

    private AnalyticsDTO.CategoryBreakdownDTO calculateCategoryBreakdown(UUID userId) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime currentPeriodStart = now.minusDays(30);
        LocalDateTime previousPeriodStart = now.minusDays(60);

        var currentData = getCategoryDataForPeriod(userId, currentPeriodStart, now);
        var previousData = getCategoryDataForPeriod(userId, previousPeriodStart, currentPeriodStart);

        double totalCurrent = currentData.values().stream().mapToDouble(Double::doubleValue).sum();

        Map<String, AnalyticsDTO.CategoryStats> categories = new LinkedHashMap<>();
        String topCategory = null;
        double topWeight = 0.0;
        String fastestGrowingCategory = null;
        double fastestGrowth = Double.NEGATIVE_INFINITY;

        for (Map.Entry<String, Double> entry : currentData.entrySet()) {
            String category = entry.getKey();
            double currentWeight = entry.getValue();
            double previousWeight = previousData.getOrDefault(category, 0.0);

            double percentage = totalCurrent > 0 ? (currentWeight / totalCurrent) * 100 : 0.0;
            double trend = previousWeight > 0
                    ? ((currentWeight - previousWeight) / previousWeight) * 100
                    : (currentWeight > 0 ? 100.0 : 0.0);

            double co2Saved = currentWeight * AVOIDED_FACTORS.getOrDefault(category.toLowerCase(), 0.0);

            categories.put(category, AnalyticsDTO.CategoryStats.builder()
                    .totalKg(round(currentWeight, 2))
                    .percentage(round(percentage, 1))
                    .trend(round(trend, 1))
                    .co2Saved(round(co2Saved, 2))
                    .build());

            if (currentWeight > topWeight) {
                topWeight = currentWeight;
                topCategory = category;
            }

            if (trend > fastestGrowth) {
                fastestGrowth = trend;
                fastestGrowingCategory = category;
            }
        }

        return AnalyticsDTO.CategoryBreakdownDTO.builder()
                .categories(categories)
                .topCategory(topCategory)
                .fastestGrowingCategory(fastestGrowingCategory)
                .build();
    }

    private Map<String, Double> getCategoryDataForPeriod(UUID userId, LocalDateTime start, LocalDateTime end) {
        var results = dsl.select(
                        WASTE_CATEGORIES.NAME,
                        coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO)
                )
                .from(WASTE_ENTRIES)
                .leftJoin(WASTE_CATEGORIES).on(WASTE_ENTRIES.CATEGORY_ID.eq(WASTE_CATEGORIES.ID))
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.CREATED_AT.between(start, end)))
                .groupBy(WASTE_CATEGORIES.NAME)
                .fetch();

        Map<String, Double> data = new LinkedHashMap<>();
        for (Record r : results) {
            String category = r.get(WASTE_CATEGORIES.NAME);
            if (category == null) category = "general";
            data.put(category, r.get(1, BigDecimal.class).doubleValue());
        }
        return data;
    }

    private AnalyticsDTO.DisposalEffectivenessDTO calculateDisposalEffectiveness(UUID userId) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startDate = now.minusDays(30);

        BigDecimal totalWeight = dsl.select(coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO))
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.CREATED_AT.ge(startDate)))
                .fetchOneInto(BigDecimal.class);

        double total = totalWeight.doubleValue();
        if (total == 0) {
            return AnalyticsDTO.DisposalEffectivenessDTO.builder()
                    .recyclingRate(0.0)
                    .compostingRate(0.0)
                    .landfillRate(0.0)
                    .methodBreakdown(Collections.emptyMap())
                    .build();
        }

        BigDecimal recycledKg = dsl.select(coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO))
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.DISPOSAL_METHOD.in(RECYCLE_METHODS))
                        .and(WASTE_ENTRIES.CREATED_AT.ge(startDate)))
                .fetchOneInto(BigDecimal.class);

        BigDecimal compostedKg = dsl.select(coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO))
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.DISPOSAL_METHOD.in(COMPOST_METHODS))
                        .and(WASTE_ENTRIES.CREATED_AT.ge(startDate)))
                .fetchOneInto(BigDecimal.class);

        BigDecimal landfillKg = dsl.select(coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO))
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.DISPOSAL_METHOD.eq("landfill"))
                        .and(WASTE_ENTRIES.CREATED_AT.ge(startDate)))
                .fetchOneInto(BigDecimal.class);

        double recyclingRate = (recycledKg.doubleValue() / total) * 100;
        double compostingRate = (compostedKg.doubleValue() / total) * 100;
        double landfillRate = (landfillKg.doubleValue() / total) * 100;

        Map<String, Double> methodBreakdown = new LinkedHashMap<>();
        var methodData = dsl.select(
                        WASTE_ENTRIES.DISPOSAL_METHOD,
                        coalesce(sum(WASTE_ENTRIES.WEIGHT_KG), BigDecimal.ZERO)
                )
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.CREATED_AT.ge(startDate)))
                .groupBy(WASTE_ENTRIES.DISPOSAL_METHOD)
                .fetch();

        for (Record r : methodData) {
            String method = r.get(WASTE_ENTRIES.DISPOSAL_METHOD);
            double weight = r.get(1, BigDecimal.class).doubleValue();
            methodBreakdown.put(method, round((weight / total) * 100, 1));
        }

        return AnalyticsDTO.DisposalEffectivenessDTO.builder()
                .recyclingRate(round(recyclingRate, 1))
                .compostingRate(round(compostingRate, 1))
                .landfillRate(round(landfillRate, 1))
                .methodBreakdown(methodBreakdown)
                .build();
    }

    private AnalyticsDTO.AnomalyDTO detectAnomalies(UUID userId) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startDate = now.minusDays(90);

        var entries = dsl.select(
                        WASTE_ENTRIES.ID,
                        WASTE_ENTRIES.NAME,
                        WASTE_ENTRIES.WEIGHT_KG,
                        WASTE_ENTRIES.CREATED_AT
                )
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.CREATED_AT.ge(startDate)))
                .orderBy(WASTE_ENTRIES.CREATED_AT.desc())
                .fetch();

        if (entries.isEmpty()) {
            return AnalyticsDTO.AnomalyDTO.builder()
                    .anomalies(Collections.emptyList())
                    .totalAnomalies(0)
                    .build();
        }

        List<Double> weights = entries.stream()
                .map(r -> r.get(WASTE_ENTRIES.WEIGHT_KG).doubleValue())
                .collect(Collectors.toList());

        double mean = weights.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double stdDev = calculateStdDev(weights);

        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        List<AnalyticsDTO.AnomalyEntry> anomalies = new ArrayList<>();

        for (Record r : entries) {
            double weight = r.get(WASTE_ENTRIES.WEIGHT_KG).doubleValue();
            double deviation = Math.abs(weight - mean);

            if (stdDev > 0 && deviation > 2 * stdDev) {
                anomalies.add(AnalyticsDTO.AnomalyEntry.builder()
                        .entryId(r.get(WASTE_ENTRIES.ID).toString())
                        .name(r.get(WASTE_ENTRIES.NAME))
                        .weightKg(round(weight, 2))
                        .expectedWeight(round(mean, 2))
                        .deviation(round(deviation / stdDev, 2))
                        .date(r.get(WASTE_ENTRIES.CREATED_AT).toLocalDate().format(dateFmt))
                        .build());
            }
        }

        return AnalyticsDTO.AnomalyDTO.builder()
                .anomalies(anomalies)
                .totalAnomalies(anomalies.size())
                .build();
    }

    private AnalyticsDTO.TrendDTO calculateTrend(UUID userId, int days) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startDate = now.minusDays(days);

        var dailyData = dsl.select(
                        WASTE_ENTRIES.CREATED_AT,
                        WASTE_ENTRIES.WEIGHT_KG
                )
                .from(WASTE_ENTRIES)
                .where(WASTE_ENTRIES.USER_ID.eq(userId)
                        .and(WASTE_ENTRIES.DELETED_AT.isNull())
                        .and(WASTE_ENTRIES.CREATED_AT.ge(startDate)))
                .orderBy(WASTE_ENTRIES.CREATED_AT.asc())
                .fetch();

        Map<LocalDate, Double> dailyTotals = new LinkedHashMap<>();
        for (Record r : dailyData) {
            LocalDate date = r.get(WASTE_ENTRIES.CREATED_AT).toLocalDate();
            double weight = r.get(WASTE_ENTRIES.WEIGHT_KG).doubleValue();
            dailyTotals.merge(date, weight, Double::sum);
        }

        if (dailyTotals.size() < 2) {
            return AnalyticsDTO.TrendDTO.builder()
                    .slope(0.0)
                    .rSquared(0.0)
                    .direction("insufficient_data")
                    .projectedMonthlyKg(0.0)
                    .build();
        }

        List<Double> xValues = new ArrayList<>();
        List<Double> yValues = new ArrayList<>();

        LocalDate firstDate = dailyTotals.keySet().iterator().next();
        for (Map.Entry<LocalDate, Double> entry : dailyTotals.entrySet()) {
            xValues.add((double) java.time.temporal.ChronoUnit.DAYS.between(firstDate, entry.getKey()));
            yValues.add(entry.getValue());
        }

        LinearRegressionResult regression = linearRegression(xValues, yValues);

        String direction;
        if (regression.slope > 0.01) {
            direction = "increasing";
        } else if (regression.slope < -0.01) {
            direction = "decreasing";
        } else {
            direction = "stable";
        }

        double projectedMonthlyKg = regression.slope * 30 + regression.intercept;
        projectedMonthlyKg = Math.max(0, projectedMonthlyKg);

        return AnalyticsDTO.TrendDTO.builder()
                .slope(round(regression.slope, 4))
                .rSquared(round(regression.rSquared, 4))
                .direction(direction)
                .projectedMonthlyKg(round(projectedMonthlyKg, 2))
                .build();
    }

    private LinearRegressionResult linearRegression(List<Double> xValues, List<Double> yValues) {
        int n = xValues.size();
        if (n < 2) {
            return new LinearRegressionResult(0.0, 0.0, 0.0);
        }

        double sumX = 0.0, sumY = 0.0, sumXY = 0.0, sumX2 = 0.0, sumY2 = 0.0;

        for (int i = 0; i < n; i++) {
            double x = xValues.get(i);
            double y = yValues.get(i);
            sumX += x;
            sumY += y;
            sumXY += x * y;
            sumX2 += x * x;
            sumY2 += y * y;
        }

        double denominator = (n * sumX2 - sumX * sumX);
        double slope = denominator != 0 ? (n * sumXY - sumX * sumY) / denominator : 0.0;
        double intercept = (sumY - slope * sumX) / n;

        double ssTot = sumY2 - (sumY * sumY) / n;
        double ssRes = 0.0;
        for (int i = 0; i < n; i++) {
            double predicted = slope * xValues.get(i) + intercept;
            ssRes += Math.pow(yValues.get(i) - predicted, 2);
        }

        double rSquared = ssTot != 0 ? 1.0 - (ssRes / ssTot) : 0.0;
        rSquared = Math.max(0, Math.min(1, rSquared));

        return new LinearRegressionResult(slope, intercept, rSquared);
    }

    private double calculateStdDev(List<Double> values) {
        if (values.size() < 2) return 0.0;

        double mean = values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double variance = values.stream()
                .mapToDouble(v -> Math.pow(v - mean, 2))
                .average()
                .orElse(0.0);

        return Math.sqrt(variance);
    }

    private double round(double value, int places) {
        double scale = Math.pow(10, places);
        return Math.round(value * scale) / scale;
    }

    private static class LinearRegressionResult {
        final double slope;
        final double intercept;
        final double rSquared;

        LinearRegressionResult(double slope, double intercept, double rSquared) {
            this.slope = slope;
            this.intercept = intercept;
            this.rSquared = rSquared;
        }
    }
}
