package com.compo.mdm.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecordVersionResponse {
    private Integer version;
    private JsonNode data;
    private List<String> changedFields;
    private LocalDateTime createdAt;
    private UUID createdBy;
}
