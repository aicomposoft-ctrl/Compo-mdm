package com.compo.mdm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalculationResultResponse {
    private Long totalRecords;
    private Integer calculatedCount;
    private List<String> errors;
    private String message;
}
