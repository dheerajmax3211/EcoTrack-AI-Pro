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
public class ChallengeDTO {
    private String id;
    private String name;
    private String description;
    private String type;
    private BigDecimal targetValue;
    private String reward;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Integer participants;
    private Boolean isJoined;
}
