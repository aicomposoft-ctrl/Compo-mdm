package com.compo.mdm.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;
import java.util.UUID;

@Data
public class MergeDuplicatesRequest {
    @NotNull(message = "ID золотой записи обязателен")
    private UUID goldenRecordId;
    
    // Маппинг полей: какие поля из каких записей использовать
    // Ключ - имя поля, значение - ID записи, из которой брать значение
    private Map<String, UUID> fieldMapping;
    
    // Удалить ли дубликаты после слияния (soft delete)
    private Boolean deleteDuplicates = true;
}
