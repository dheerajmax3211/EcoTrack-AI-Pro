package com.ecotrack.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class WasteEntryRequest {
    @NotBlank(message = "Name is required")
    private String name;

    private String category;

    private String subcategory;

    @NotNull(message = "Weight is required")
    @Positive(message = "Weight must be positive")
    private BigDecimal weightKg;

    @Builder.Default
    private Integer quantity = 1;

    @NotBlank(message = "Disposal method is required")
    private String disposalMethod;

    private String location;

    private String notes;
}
