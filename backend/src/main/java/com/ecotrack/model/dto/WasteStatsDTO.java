package com.ecotrack.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WasteStatsDTO {
    private BigDecimal totalWeightKg;
    private BigDecimal recycledKg;
    private BigDecimal compostedKg;
    private BigDecimal landfillKg;
    private Long totalEntries;
    private BigDecimal co2SavedKg;
}
