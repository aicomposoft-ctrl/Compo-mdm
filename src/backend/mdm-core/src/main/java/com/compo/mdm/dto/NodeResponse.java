package com.compo.mdm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NodeResponse {
    private UUID id; // ID узла в графе
    private UUID recordId;
    private String recordName;
    private UUID modelId;
    private String modelName;
    private Integer level;
}
