package com.compo.mdm.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateRecordHierarchyRequest {

    @NotNull(message = "ID родительской записи обязателен")
    private UUID parentRecordId;

    private String hierarchyType; // Опционально, по умолчанию "default"
}
