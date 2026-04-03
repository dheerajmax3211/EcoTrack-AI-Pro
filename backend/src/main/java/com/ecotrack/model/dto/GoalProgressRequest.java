package com.ecotrack.model.dto;

import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoalProgressRequest {
    @Positive(message = "Amount must be positive")
    private BigDecimal amountKg;

    private String notes;
}
