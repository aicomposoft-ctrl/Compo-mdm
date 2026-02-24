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
public class BatchCreateRelationshipResponse {
    private Integer totalCount;
    private Integer successCount;
    private Integer errorCount;
    private List<RelationshipResponse> createdRelationships;
    private List<ErrorResponse> errors;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ErrorResponse {
        private java.util.UUID recordId;
        private String errorMessage;
    }
}
