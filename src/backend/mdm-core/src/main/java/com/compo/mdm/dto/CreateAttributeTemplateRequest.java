package com.compo.mdm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateAttributeTemplateRequest {
    private String name;
    private String dataType;
    private String description;
    private Map<String, Object> validationRules;
    private String unit;
}
