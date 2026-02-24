package com.compo.mdm.dto;

import com.compo.mdm.entity.RawDataRecord;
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
public class RawDataRecordResponse {
    
    private UUID id;
    private UUID dataSourceId;
    private String dataSourceName;
    private JsonNode rawData;
    private JsonNode metadata;
    private RawDataRecord.Status status;
    private String errorMessage;
    private LocalDateTime processedAt;
    private UUID processedRecordId;
    private JsonNode processingMetadata;
    private UUID tenantId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    public static RawDataRecordResponse fromEntity(RawDataRecord record, ObjectMapper objectMapper) {
        try {
            JsonNode rawDataNode = objectMapper.valueToTree(record.getRawData());
            
            JsonNode metadataNode = null;
            if (record.getMetadata() != null) {
                metadataNode = objectMapper.valueToTree(record.getMetadata());
            }
            
            JsonNode processingMetadataNode = null;
            if (record.getProcessingMetadata() != null) {
                processingMetadataNode = objectMapper.valueToTree(record.getProcessingMetadata());
            }
            
            return RawDataRecordResponse.builder()
                    .id(record.getId())
                    .dataSourceId(record.getDataSource().getId())
                    .dataSourceName(record.getDataSource().getName())
                    .rawData(rawDataNode)
                    .metadata(metadataNode)
                    .status(record.getStatus())
                    .errorMessage(record.getErrorMessage())
                    .processedAt(record.getProcessedAt())
                    .processedRecordId(record.getProcessedRecord() != null ? record.getProcessedRecord().getId() : null)
                    .processingMetadata(processingMetadataNode)
                    .tenantId(record.getTenantId())
                    .createdAt(record.getCreatedAt())
                    .updatedAt(record.getUpdatedAt())
                    .build();
        } catch (Exception e) {
            throw new RuntimeException("Error converting RawDataRecord to response", e);
        }
    }
}
