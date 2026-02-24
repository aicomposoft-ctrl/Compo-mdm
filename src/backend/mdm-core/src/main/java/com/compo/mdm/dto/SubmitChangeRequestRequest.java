package com.compo.mdm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.Map;

@Data
public class SubmitChangeRequestRequest {
    
    @NotNull(message = "Изменения обязательны")
    private Map<String, Object> changes;
    
    @NotBlank(message = "Причина изменений обязательна")
    @Size(max = 1000, message = "Причина не должна превышать 1000 символов")
    private String reason;
}
