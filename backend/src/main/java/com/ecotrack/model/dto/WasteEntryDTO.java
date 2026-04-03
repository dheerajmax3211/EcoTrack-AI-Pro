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
public class WasteEntryDTO {
    private String id;
    private String name;
    private String category;
    private String subcategory;
    private BigDecimal weightKg;
    private Integer quantity;
    private String disposalMethod;
    private String location;
    private String notes;
    private BigDecimal aiConfidence;
    private String aiSuggestedCategory;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
