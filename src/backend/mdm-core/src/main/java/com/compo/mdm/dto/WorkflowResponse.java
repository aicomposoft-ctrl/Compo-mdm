package com.compo.mdm.dto;

import com.compo.mdm.entity.Workflow;
import com.compo.mdm.entity.WorkflowStep;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowResponse {
    private UUID id;
    private String name;
    private UUID modelId;
    private String modelName;
    private String description;
    private Workflow.Status status;
    private UUID createdBy;
    private String createdByUsername;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<WorkflowStepResponse> steps;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WorkflowStepResponse {
        private UUID id;
        private Integer stepOrder;
        private UUID roleId;
        private String roleName;
        private WorkflowStep.ActionType actionType;
        private Boolean isRequired;
        private Boolean canDelegate;
    }
}
