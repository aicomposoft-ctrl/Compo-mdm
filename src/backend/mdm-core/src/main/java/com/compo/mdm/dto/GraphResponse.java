package com.compo.mdm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GraphResponse {
    private List<NodeResponse> nodes;
    private List<EdgeResponse> edges;
    private UUID centerNodeId;
    private Integer filteredNodeCount;
    private Long totalNodeCount;
}
