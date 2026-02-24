package com.compo.mdm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateSavedFilterRequest {
    
    @NotBlank(message = "Название фильтра обязательно")
    private String name;
    
    private String description;
    
    @NotNull(message = "Параметры фильтра обязательны")
    private SearchRecordsParams filters;
    
    private Boolean isShared = false;
}
