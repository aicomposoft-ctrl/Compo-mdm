package com.compo.mdm.dto;

import jakarta.validation.constraints.NotBlank;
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
public class CreateTaxonomyCategoryRequest {

    @NotBlank(message = "Название категории обязательно")
    @Size(min = 1, max = 255, message = "Название категории должно быть от 1 до 255 символов")
    private String name;

    @Size(max = 1000, message = "Описание не должно превышать 1000 символов")
    private String description;

    @Size(max = 100, message = "Код категории не должен превышать 100 символов")
    private String code;

    private UUID parentId;
}
