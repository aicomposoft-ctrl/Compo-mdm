package com.compo.mdm.dto;

import com.compo.mdm.entity.DataSource;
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
public class DataSourceResponse {
    
    private UUID id;
    private String name;
    private String description;
    private DataSource.SourceType sourceType;
    private JsonNode connectionConfig;
    private JsonNode metadata;
    private DataSource.Status status;
    private LocalDateTime lastSyncAt;
    private String syncSchedule;
    private UUID tenantId;
    private UUID createdBy;
    private LocalDateTime createdAt;
    private UUID updatedBy;
    private LocalDateTime updatedAt;
    
    public static DataSourceResponse fromEntity(DataSource dataSource, ObjectMapper objectMapper) {
        try {
            JsonNode connectionConfigNode = null;
            if (dataSource.getConnectionConfig() != null) {
                connectionConfigNode = objectMapper.valueToTree(dataSource.getConnectionConfig());
            }
            
            JsonNode metadataNode = null;
            if (dataSource.getMetadata() != null) {
                metadataNode = objectMapper.valueToTree(dataSource.getMetadata());
            }
            
            return DataSourceResponse.builder()
                    .id(dataSource.getId())
                    .name(dataSource.getName())
                    .description(dataSource.getDescription())
                    .sourceType(dataSource.getSourceType())
                    .connectionConfig(connectionConfigNode)
                    .metadata(metadataNode)
                    .status(dataSource.getStatus())
                    .lastSyncAt(dataSource.getLastSyncAt())
                    .syncSchedule(dataSource.getSyncSchedule())
                    .tenantId(dataSource.getTenantId())
                    .createdBy(dataSource.getCreatedBy())
                    .createdAt(dataSource.getCreatedAt())
                    .updatedBy(dataSource.getUpdatedBy())
                    .updatedAt(dataSource.getUpdatedAt())
                    .build();
        } catch (Exception e) {
            throw new RuntimeException("Error converting DataSource to response", e);
        }
    }
}
