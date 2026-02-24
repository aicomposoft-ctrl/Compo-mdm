package com.compo.mdm.dto;

import com.compo.mdm.entity.DuplicateMatchingRule;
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
public class DuplicateMatchingRuleResponse {
    private UUID id;
    private UUID modelId;
    private String attributeName;
    private Float weight;
    private DuplicateMatchingRule.Algorithm algorithm;
    private Float threshold;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
