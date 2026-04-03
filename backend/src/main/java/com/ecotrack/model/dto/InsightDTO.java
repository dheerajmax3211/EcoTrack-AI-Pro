package com.ecotrack.model.dto;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InsightDTO {
    private String id;
    private String insightType;
    private String title;
    private String recommendation;
    private String priority;
    private String category;
    private String tips;
    private LocalDateTime createdAt;

    public List<String> getTipsList() {
        if (tips == null || tips.isBlank()) return new ArrayList<>();
        try {
            ObjectMapper mapper = new ObjectMapper();
            return mapper.readValue(tips, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            // If it's not JSON, treat as single tip
            return List.of(tips);
        }
    }
}
