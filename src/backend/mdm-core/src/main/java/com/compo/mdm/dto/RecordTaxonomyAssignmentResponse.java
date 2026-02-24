package com.compo.mdm.dto;

import com.compo.mdm.entity.RecordTaxonomyAssignment;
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
public class RecordTaxonomyAssignmentResponse {
    private UUID id;
    private UUID recordId;
    private UUID categoryId;
    private String categoryName;
    private UUID taxonomyId;
    private String taxonomyName;
    private LocalDateTime createdAt;
    private UUID createdBy;

    public static RecordTaxonomyAssignmentResponse fromEntity(RecordTaxonomyAssignment assignment) {
        return RecordTaxonomyAssignmentResponse.builder()
                .id(assignment.getId())
                .recordId(assignment.getRecord().getId())
                .categoryId(assignment.getCategory().getId())
                .categoryName(assignment.getCategory().getName())
                .taxonomyId(assignment.getCategory().getTaxonomy().getId())
                .taxonomyName(assignment.getCategory().getTaxonomy().getName())
                .createdAt(assignment.getCreatedAt())
                .createdBy(assignment.getCreatedBy())
                .build();
    }
}
