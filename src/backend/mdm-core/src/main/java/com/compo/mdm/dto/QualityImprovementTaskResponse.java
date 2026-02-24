package com.compo.mdm.dto;

import com.compo.mdm.entity.QualityImprovementTask;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QualityImprovementTaskResponse {
    private UUID id;
    private UUID planId;
    private String description;
    private QualityImprovementTask.Status status;
    private UUID assignedToId;
    private String assignedToUsername;
    private LocalDate dueDate;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
