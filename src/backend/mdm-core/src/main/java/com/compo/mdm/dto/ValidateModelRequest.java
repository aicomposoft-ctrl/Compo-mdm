package com.compo.mdm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ValidateModelRequest {
    private String name;
    private String description;
    private List<ValidateAttributeRequest> attributes;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ValidateAttributeRequest {
        private String name;
        private String dataType;
        private Boolean required;
        private Boolean uniqueConstraint;
        private Map<String, Object> validationRules;
        private String unit;
        private String description;
    }
}
