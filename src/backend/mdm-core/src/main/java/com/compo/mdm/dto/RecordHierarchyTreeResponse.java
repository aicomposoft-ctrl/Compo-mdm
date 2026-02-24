package com.compo.mdm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecordHierarchyTreeResponse {
    private UUID recordId;
    private List<UUID> parentIds = new ArrayList<>();
    private List<UUID> childrenIds = new ArrayList<>();
    private List<RecordPathItem> pathFromRoot = new ArrayList<>();
    private String hierarchyType;
    private Integer level;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecordPathItem {
        private UUID recordId;
        private String recordName; // Извлекается из data записи
    }
}
