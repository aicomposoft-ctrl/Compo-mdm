package com.compo.mdm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QualityIssueResponse {
    private UUID metricId;
    private String metricName;
    private Long affectedRecords;
    private BigDecimal averageScore;
}
