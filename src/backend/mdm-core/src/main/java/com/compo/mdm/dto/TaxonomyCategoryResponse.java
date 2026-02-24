package com.compo.mdm.dto;

import com.compo.mdm.entity.TaxonomyCategory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaxonomyCategoryResponse {
    private UUID id;
    private UUID taxonomyId;
    private String taxonomyName;
    private UUID parentId;
    private String parentName;
    private String name;
    private String description;
    private String code;
    private Integer level;
    private String path;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<TaxonomyCategoryResponse> children;

    public static TaxonomyCategoryResponse fromEntity(TaxonomyCategory category, boolean includeChildren) {
        TaxonomyCategoryResponse response = TaxonomyCategoryResponse.builder()
                .id(category.getId())
                .taxonomyId(category.getTaxonomy().getId())
                .taxonomyName(category.getTaxonomy().getName())
                .parentId(category.getParent() != null ? category.getParent().getId() : null)
                .parentName(category.getParent() != null ? category.getParent().getName() : null)
                .name(category.getName())
                .description(category.getDescription())
                .code(category.getCode())
                .level(category.getLevel())
                .path(category.getPath())
                .createdAt(category.getCreatedAt())
                .updatedAt(category.getUpdatedAt())
                .build();

        if (includeChildren && category.getChildren() != null && !category.getChildren().isEmpty()) {
            response.setChildren(category.getChildren().stream()
                    .map(child -> fromEntity(child, true))
                    .collect(Collectors.toList()));
        }

        return response;
    }

    public static TaxonomyCategoryResponse fromEntity(TaxonomyCategory category) {
        return fromEntity(category, false);
    }
}
