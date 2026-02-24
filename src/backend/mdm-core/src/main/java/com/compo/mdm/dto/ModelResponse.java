package com.compo.mdm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelResponse {

    private UUID id;
    private String name;
    private String description;
    private Integer version;
    private UUID tenantId;
    private List<AttributeResponse> attributes;
    private LocalDateTime createdAt;
    private UUID createdBy;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AttributeResponse {
        private UUID id;
        private String name;
        private String type;
        private Boolean required;
        private Boolean uniqueConstraint;
        private String unit;
        private UUID referenceModelId;
        private String enumValues;
        private String compositeSchema;
        private String defaultValue;
        private String validationRules;
        private String description;
    }
}
