package com.compo.mdm.dto;

import com.compo.mdm.entity.WorkflowStep;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class CreateWorkflowRequest {
    
    @NotBlank(message = "Название workflow обязательно")
    @Size(min = 3, max = 255, message = "Название должно быть от 3 до 255 символов")
    private String name;
    
    @Size(max = 1000, message = "Описание не должно превышать 1000 символов")
    private String description;
    
    @NotNull(message = "ID модели обязателен")
    private UUID modelId;
    
    @NotEmpty(message = "Должен быть указан хотя бы один шаг")
    @Valid
    private List<WorkflowStepRequest> steps;
    
    @Data
    public static class WorkflowStepRequest {
        @NotNull(message = "Порядок шага обязателен")
        private Integer order;
        
        @NotNull(message = "ID роли обязателен")
        private UUID roleId;
        
        @NotNull(message = "Тип действия обязателен")
        private WorkflowStep.ActionType actionType;
        
        private Boolean isRequired = true;
        
        private Boolean canDelegate = false;
    }
}
