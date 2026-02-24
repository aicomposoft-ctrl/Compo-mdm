package com.compo.mdm.dto;

import com.compo.mdm.entity.Taxonomy;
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
public class TaxonomyResponse {
    private UUID id;
    private String name;
    private String description;
    private UUID modelId;
    private String modelName;
    private UUID tenantId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private UUID createdBy;

    public static TaxonomyResponse fromEntity(Taxonomy taxonomy) {
        return TaxonomyResponse.builder()
                .id(taxonomy.getId())
                .name(taxonomy.getName())
                .description(taxonomy.getDescription())
                .modelId(taxonomy.getModel().getId())
                .modelName(taxonomy.getModel().getName())
                .tenantId(taxonomy.getTenantId())
                .createdAt(taxonomy.getCreatedAt())
                .updatedAt(taxonomy.getUpdatedAt())
                .createdBy(taxonomy.getCreatedBy())
                .build();
    }
}
