package com.compo.mdm.dto;

import com.compo.mdm.entity.Attribute;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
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
public class UpdateModelRequest {

    @Size(min = 3, max = 255, message = "Название модели должно быть от 3 до 255 символов")
    private String name;

    @Size(max = 1000, message = "Описание не должно превышать 1000 символов")
    private String description;

    @Valid
    @Builder.Default
    private List<UpdateAttributeRequest> attributes = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateAttributeRequest {
        private UUID id; // Для обновления существующего атрибута
        private String name;
        private Attribute.AttributeType type;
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
