package com.ecotrack.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoalDTO {
    private String id;
    private String goalName;
    private String description;
    private String targetCategory;
    private BigDecimal targetKg;
    private BigDecimal currentKg;
    private LocalDate startDate;
    private LocalDate endDate;
    private Boolean isActive;
    private Boolean isCompleted;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
}
