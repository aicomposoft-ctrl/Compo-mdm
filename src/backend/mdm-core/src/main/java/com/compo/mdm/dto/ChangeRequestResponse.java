package com.compo.mdm.dto;

import com.compo.mdm.entity.ChangeRequest;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChangeRequestResponse {
    private UUID id;
    private UUID recordId;
    private Map<String, Object> changes; // Parsed JSON
    private String reason;
    private ChangeRequest.Status status;
    private UUID requestedBy;
    private String requestedByUsername;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private UUID workflowInstanceId;
}
