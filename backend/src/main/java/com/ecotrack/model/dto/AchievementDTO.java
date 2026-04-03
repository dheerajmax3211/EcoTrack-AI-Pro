package com.ecotrack.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AchievementDTO {
    private String id;
    private String type;
    private String name;
    private String description;
    private String icon;
    private LocalDateTime unlockedAt;
    private BigDecimal progress;
    private BigDecimal required;
}
