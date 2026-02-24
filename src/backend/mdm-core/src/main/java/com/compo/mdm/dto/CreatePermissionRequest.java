package com.compo.mdm.dto;

import com.compo.mdm.entity.Permission;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreatePermissionRequest {
    
    @NotBlank(message = "Название разрешения обязательно")
    private String name;
    
    @NotNull(message = "Тип ресурса обязателен")
    private Permission.ResourceType resourceType;
    
    @NotNull(message = "Действие обязательно")
    private Permission.Action action;
    
    private String description;
}
