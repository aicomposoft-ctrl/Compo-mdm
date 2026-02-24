package com.compo.mdm.dto;

import com.compo.mdm.entity.WorkflowApproval;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalResponse {
    private UUID id;
    private UUID instanceId;
    private UUID stepId;
    private Integer stepOrder;
    private UUID approverId;
    private String approverUsername;
    private WorkflowApproval.Status status;
    private String comment;
    private LocalDateTime approvedAt;
    private UUID workflowInstanceId;
    private WorkflowInstanceStatus workflowStatus;
    private Integer currentStep;
    
    public enum WorkflowInstanceStatus {
        PENDING, IN_PROGRESS, APPROVED, REJECTED, CANCELLED
    }
}
