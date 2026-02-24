package com.compo.mdm.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VisualModelStructureResponse {
    private VisualModelNode model;
    private List<VisualModelNode> relatedModels;
    private List<VisualRelationshipEdge> relationships;
    private LayoutData layout;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VisualModelNode {
        private UUID id;
        private String name;
        private String description;
        private List<VisualAttributeNode> attributes;
        private Position position;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VisualAttributeNode {
        private UUID id;
        private String name;
        private String dataType;
        private Boolean required;
        private Boolean uniqueConstraint;
        private Map<String, Object> validationRules;
        private String unit;
        private String description;
        private Position position;
        private UUID parentModelId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VisualRelationshipEdge {
        private UUID id;
        private UUID sourceModelId;
        private UUID targetModelId;
        private String relationshipType;
        private String relationshipTypeName;
        private String cardinality; // ONE_TO_ONE, ONE_TO_MANY, MANY_TO_MANY
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Position {
        private Float x;
        private Float y;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LayoutData {
        private Position modelPosition;
        private Map<String, Position> attributePositions;
    }
}
