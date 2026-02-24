package com.compo.mdm.dto;

import com.compo.mdm.entity.Attribute.AttributeType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateAttributeRequest {

    @NotBlank(message = "Название атрибута обязательно")
    @Size(min = 1, max = 255, message = "Название атрибута должно быть от 1 до 255 символов")
    private String name;

    @NotNull(message = "Тип атрибута обязателен")
    private AttributeType type;

    @Builder.Default
    private Boolean required = false;

    @Builder.Default
    private Boolean uniqueConstraint = false;

    @Size(max = 50, message = "Единицы измерения не должны превышать 50 символов")
    private String unit;

    private UUID referenceModelId; // для reference и reference_array типов

    private String enumValues; // JSON array as string для enum типа

    private String compositeSchema; // JSON object as string для composite типа

    private String defaultValue; // JSON value as string

    private String validationRules; // JSON object as string

    @Size(max = 1000, message = "Описание не должно превышать 1000 символов")
    private String description;
}
