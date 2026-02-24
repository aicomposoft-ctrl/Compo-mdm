package com.compo.mdm.dto;

import com.compo.mdm.entity.MappingExecution;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MappingExecutionResponse {
    
    private UUID id;
    private UUID mappingId;
    private String mappingName;
    private UUID rawDataRecordId;
    private MappingExecution.Status status;
    private JsonNode sourceData;
    private JsonNode mappedData;
    private JsonNode transformedData;
    private String errorMessage;
    private JsonNode executionMetadata;
    private UUID createdRecordId;
    private UUID tenantId;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    
    public static MappingExecutionResponse fromEntity(MappingExecution execution, ObjectMapper objectMapper) {
        try {
            JsonNode sourceDataNode = null;
            if (execution.getSourceData() != null) {
                sourceDataNode = objectMapper.valueToTree(execution.getSourceData());
            }
            
            JsonNode mappedDataNode = null;
            if (execution.getMappedData() != null) {
                mappedDataNode = objectMapper.valueToTree(execution.getMappedData());
            }
            
            JsonNode transformedDataNode = null;
            if (execution.getTransformedData() != null) {
                transformedDataNode = objectMapper.valueToTree(execution.getTransformedData());
            }
            
            JsonNode executionMetadataNode = null;
            if (execution.getExecutionMetadata() != null) {
                executionMetadataNode = objectMapper.valueToTree(execution.getExecutionMetadata());
            }
            
            return MappingExecutionResponse.builder()
                    .id(execution.getId())
                    .mappingId(execution.getMapping().getId())
                    .mappingName(execution.getMapping().getName())
                    .rawDataRecordId(execution.getRawDataRecord() != null ? execution.getRawDataRecord().getId() : null)
                    .status(execution.getStatus())
                    .sourceData(sourceDataNode)
                    .mappedData(mappedDataNode)
                    .transformedData(transformedDataNode)
                    .errorMessage(execution.getErrorMessage())
                    .executionMetadata(executionMetadataNode)
                    .createdRecordId(execution.getCreatedRecord() != null ? execution.getCreatedRecord().getId() : null)
                    .tenantId(execution.getTenantId())
                    .startedAt(execution.getStartedAt())
                    .completedAt(execution.getCompletedAt())
                    .createdAt(execution.getCreatedAt())
                    .build();
        } catch (Exception e) {
            throw new RuntimeException("Error converting MappingExecution to response", e);
        }
    }
}
