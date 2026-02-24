package com.compo.mdm.dto;

import com.compo.mdm.entity.DataQualityMetric;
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
public class DataQualityMetricResponse {
    private UUID id;
    private UUID modelId;
    private String name;
    private DataQualityMetric.Type type;
    private BigDecimal weight;
    private Map<String, Object> config;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
