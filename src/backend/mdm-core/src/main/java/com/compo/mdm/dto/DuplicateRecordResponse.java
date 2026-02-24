package com.compo.mdm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DuplicateRecordResponse {
    private UUID id;
    private UUID recordId;
    private Map<String, Object> recordData;
    private Boolean isGolden;
    private Map<String, Object> similarityDetails;
    private LocalDateTime createdAt;
}
