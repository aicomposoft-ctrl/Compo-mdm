package com.compo.mdm.dto;

import com.compo.mdm.entity.RecordHierarchy;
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
public class RecordHierarchyResponse {
    private UUID id;
    private UUID recordId;
    private UUID parentRecordId;
    private String hierarchyType;
    private Integer level;
    private String path;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static RecordHierarchyResponse fromEntity(RecordHierarchy hierarchy) {
        return RecordHierarchyResponse.builder()
                .id(hierarchy.getId())
                .recordId(hierarchy.getRecord().getId())
                .parentRecordId(hierarchy.getParentRecord() != null ? hierarchy.getParentRecord().getId() : null)
                .hierarchyType(hierarchy.getHierarchyType())
                .level(hierarchy.getLevel())
                .path(hierarchy.getPath())
                .createdAt(hierarchy.getCreatedAt())
                .updatedAt(hierarchy.getUpdatedAt())
                .build();
    }
}
