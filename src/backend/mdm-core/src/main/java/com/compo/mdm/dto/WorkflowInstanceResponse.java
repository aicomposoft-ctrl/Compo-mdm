package com.compo.mdm.dto;

import com.compo.mdm.entity.WorkflowInstance;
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
public class WorkflowInstanceResponse {
    private UUID id;
    private UUID workflowId;
    private String workflowName;
    private UUID changeRequestId;
    private UUID recordId;
    private Status status;
    private Integer currentStep;
    private Integer totalSteps;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ApprovalResponse> approvals;
    
    public enum Status {
        PENDING, IN_PROGRESS, APPROVED, REJECTED, CANCELLED
    }
}
