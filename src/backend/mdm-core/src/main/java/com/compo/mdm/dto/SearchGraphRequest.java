package com.compo.mdm.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class SearchGraphRequest {
    
    @NotNull(message = "Record ID is required")
    private UUID recordId;
    
    private String searchQuery;
    
    private UUID relationshipTypeFilter;
    
    private UUID modelFilter;
    
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime dateFrom;
    
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime dateTo;
    
    @Min(value = 1, message = "Max depth must be at least 1")
    @Max(value = 5, message = "Max depth must be at most 5")
    private Integer maxDepth; // По умолчанию 2
}
