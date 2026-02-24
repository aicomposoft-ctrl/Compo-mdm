package com.compo.mdm.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
public class CreateImprovementPlanRequest {
    
    @NotNull(message = "Model ID is required")
    private UUID modelId;
    
    @NotBlank(message = "Name is required")
    @Size(min = 1, max = 255, message = "Name must be between 1 and 255 characters")
    private String name;
    
    private String description;
    
    @NotEmpty(message = "At least one task is required")
    @Valid
    private List<TaskRequest> tasks;
    
    @Data
    public static class TaskRequest {
        @NotBlank(message = "Task description is required")
        private String description;
        
        private UUID assignedTo;
        
        private LocalDate dueDate;
    }
}
