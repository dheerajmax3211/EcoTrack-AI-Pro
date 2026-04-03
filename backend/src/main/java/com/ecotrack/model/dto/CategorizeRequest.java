package com.ecotrack.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategorizeRequest {
    @NotBlank(message = "Item name is required")
    private String itemName;

    private String description;

    private BigDecimal weightKg;
}
