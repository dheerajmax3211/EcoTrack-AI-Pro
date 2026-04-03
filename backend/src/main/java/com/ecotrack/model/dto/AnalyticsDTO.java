package com.ecotrack.model.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class AnalyticsDTO {
    private CarbonFootprintDTO carbonFootprint;
    private PredictionDTO prediction;
    private CategoryBreakdownDTO categoryBreakdown;
    private DisposalEffectivenessDTO disposalEffectiveness;
    private AnomalyDTO anomalies;
    private TrendDTO trend;

    @Data
    @Builder
    public static class CarbonFootprintDTO {
        private double totalEmissionsKg;
        private double avoidedEmissionsKg;
        private double netEmissionsKg;
        private double treesEquivalent;
        private double carMilesEquivalent;
        private double flightsEquivalent;
        private Map<String, Double> emissionsByCategory;
        private List<MonthlyEmission> monthlyTrend;
    }

    @Data
    @Builder
    public static class MonthlyEmission {
        private String month;
        private double emissions;
        private double avoided;
    }

    @Data
    @Builder
    public static class PredictionDTO {
        private List<PredictedValue> next30Days;
        private double predictedTotalKg;
        private double confidenceLevel;
        private String trendDirection;
    }

    @Data
    @Builder
    public static class PredictedValue {
        private String date;
        private double predictedKg;
        private double lowerBound;
        private double upperBound;
    }

    @Data
    @Builder
    public static class CategoryBreakdownDTO {
        private Map<String, CategoryStats> categories;
        private String topCategory;
        private String fastestGrowingCategory;
    }

    @Data
    @Builder
    public static class CategoryStats {
        private double totalKg;
        private double percentage;
        private double trend;
        private double co2Saved;
    }

    @Data
    @Builder
    public static class DisposalEffectivenessDTO {
        private double recyclingRate;
        private double compostingRate;
        private double landfillRate;
        private Map<String, Double> methodBreakdown;
    }

    @Data
    @Builder
    public static class AnomalyDTO {
        private List<AnomalyEntry> anomalies;
        private int totalAnomalies;
    }

    @Data
    @Builder
    public static class AnomalyEntry {
        private String entryId;
        private String name;
        private double weightKg;
        private double expectedWeight;
        private double deviation;
        private String date;
    }

    @Data
    @Builder
    public static class TrendDTO {
        private double slope;
        private double rSquared;
        private String direction;
        private double projectedMonthlyKg;
    }
}
