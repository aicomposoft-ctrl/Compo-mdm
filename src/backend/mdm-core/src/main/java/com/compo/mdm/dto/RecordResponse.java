package com.compo.mdm.dto;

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
public class RecordResponse {

    private UUID id;
    private UUID modelId;
    private String modelName;
    private JsonNode data; // JSON объект
    private Integer version;
    private String status;
    private UUID tenantId;
    private LocalDateTime createdAt;
    private UUID createdBy;
    private LocalDateTime updatedAt;
    private UUID updatedBy;

    // Helper method to parse data string to JsonNode
    public static RecordResponse fromEntity(com.compo.mdm.entity.Record record, ObjectMapper objectMapper) {
        try {
            JsonNode dataNode = objectMapper.readTree(record.getData());
            return RecordResponse.builder()
                    .id(record.getId())
                    .modelId(record.getModel().getId())
                    .modelName(record.getModel().getName())
                    .data(dataNode)
                    .version(record.getVersion())
                    .status(record.getStatus())
                    .tenantId(record.getTenantId())
                    .createdAt(record.getCreatedAt())
                    .createdBy(record.getCreatedBy())
                    .updatedAt(record.getUpdatedAt())
                    .updatedBy(record.getUpdatedBy())
                    .build();
        } catch (Exception e) {
            throw new RuntimeException("Error parsing record data", e);
        }
    }
}
