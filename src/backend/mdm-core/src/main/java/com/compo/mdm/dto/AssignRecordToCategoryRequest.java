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
public class AssignRecordToCategoryRequest {

    @NotNull(message = "ID категории обязателен")
    private UUID categoryId;
}
