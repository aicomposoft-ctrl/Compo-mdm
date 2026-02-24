package com.compo.mdm.dto;

import com.compo.mdm.entity.SavedFilter;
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
public class SavedFilterResponse {
    
    private UUID id;
    private UUID modelId;
    private String modelName;
    private UUID userId;
    private String userName;
    private String name;
    private String description;
    private SearchRecordsParams filters;
    private Boolean isShared;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    public static SavedFilterResponse fromEntity(SavedFilter savedFilter, ObjectMapper objectMapper) {
        try {
            SearchRecordsParams filters = objectMapper.readValue(
                savedFilter.getFilters(), 
                SearchRecordsParams.class
            );
            
            return SavedFilterResponse.builder()
                .id(savedFilter.getId())
                .modelId(savedFilter.getModel().getId())
                .modelName(savedFilter.getModel().getName())
                .userId(savedFilter.getUser().getId())
                .userName(savedFilter.getUser().getUsername())
                .name(savedFilter.getName())
                .description(savedFilter.getDescription())
                .filters(filters)
                .isShared(savedFilter.getIsShared())
                .createdAt(savedFilter.getCreatedAt())
                .updatedAt(savedFilter.getUpdatedAt())
                .build();
        } catch (Exception e) {
            throw new RuntimeException("Error converting SavedFilter to response", e);
        }
    }
}
