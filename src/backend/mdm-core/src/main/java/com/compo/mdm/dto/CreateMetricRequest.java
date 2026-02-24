package com.compo.mdm.dto;

import com.compo.mdm.entity.DataQualityMetric;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Data
public class CreateMetricRequest {
    
    @NotNull(message = "Model ID is required")
    private UUID modelId;
    
    @NotBlank(message = "Name is required")
    @Size(min = 1, max = 255, message = "Name must be between 1 and 255 characters")
    private String name;
    
    @NotNull(message = "Type is required")
    private DataQualityMetric.Type type;
    
    @NotNull(message = "Weight is required")
    @DecimalMin(value = "0.0", message = "Weight must be >= 0.0")
    @DecimalMax(value = "1.0", message = "Weight must be <= 1.0")
    private BigDecimal weight;
    
    @NotNull(message = "Config is required")
    private Map<String, Object> config;
}
