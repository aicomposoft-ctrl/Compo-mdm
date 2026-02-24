package com.compo.mdm.dto;

import com.compo.mdm.entity.Attribute;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateModelRequest {

    @NotBlank(message = "Название модели обязательно")
    @Size(min = 3, max = 255, message = "Название модели должно быть от 3 до 255 символов")
    private String name;

    @Size(max = 1000, message = "Описание не должно превышать 1000 символов")
    private String description;

    @Valid
    @Builder.Default
    private List<CreateAttributeRequest> attributes = new ArrayList<>();
}
