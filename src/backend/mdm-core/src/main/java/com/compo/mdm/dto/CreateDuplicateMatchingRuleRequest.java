package com.compo.mdm.dto;

import com.compo.mdm.entity.DuplicateMatchingRule;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateDuplicateMatchingRuleRequest {
    @NotBlank(message = "Название атрибута обязательно")
    private String attributeName;

    @NotNull(message = "Вес атрибута обязателен")
    private Float weight = 1.0f;

    @NotNull(message = "Алгоритм сопоставления обязателен")
    private DuplicateMatchingRule.Algorithm algorithm = DuplicateMatchingRule.Algorithm.EXACT;

    @NotNull(message = "Порог схожести обязателен")
    private Float threshold = 0.8f;

    private Boolean isActive = true;
}
