package com.ecotrack.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiScanResult {
    @JsonProperty("identified_item")
    private String identifiedItem;

    @JsonProperty("category")
    private String category;

    @JsonProperty("recyclable")
    private Boolean recyclable;

    @JsonProperty("estimated_weight_kg")
    private Double estimatedWeightKg;

    @JsonProperty("disposal_instructions")
    private String disposalInstructions;

    @JsonProperty("confidence")
    private Double confidence;
}
