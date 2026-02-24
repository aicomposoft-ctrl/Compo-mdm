package com.compo.mdm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QualityReportResponse {
    private UUID modelId;
    private BigDecimal averageScore;
    private Long totalRecords;
    private Map<String, Long> recordsByScoreRange;
    private List<QualityIssueResponse> topIssues;
    private List<QualityTrendResponse> trends;
}
