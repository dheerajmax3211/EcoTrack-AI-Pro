package com.ecotrack.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardDTO {
    private WasteStatsDTO wasteSummary;
    private ImpactSummaryDTO impactSummary;
    private List<GoalDTO> activeGoals;
    private Map<String, BigDecimal> wasteByCategory;
    private List<InsightDTO> recentInsights;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ImpactSummaryDTO {
        private BigDecimal co2SavedKg;
        private BigDecimal energySavedKwh;
        private BigDecimal treesEquivalent;
        private BigDecimal waterSavedLiters;
        private BigDecimal landfillDivertedKg;
    }
}
