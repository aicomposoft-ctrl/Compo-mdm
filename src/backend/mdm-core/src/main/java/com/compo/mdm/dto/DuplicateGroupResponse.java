package com.compo.mdm.dto;

import com.compo.mdm.entity.DuplicateGroup;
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
public class DuplicateGroupResponse {
    private UUID id;
    private UUID modelId;
    private String modelName;
    private DuplicateGroup.Status status;
    private Float similarityScore;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private UUID reviewedBy;
    private LocalDateTime reviewedAt;
    private List<DuplicateRecordResponse> records;
}
