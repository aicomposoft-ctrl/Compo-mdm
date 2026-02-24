package com.compo.mdm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataQualityScoreResponse {
    private UUID recordId;
    private UUID modelId;
    private BigDecimal overallScore;
    private Map<UUID, BigDecimal> metricScores;
    private LocalDateTime calculatedAt;
}
