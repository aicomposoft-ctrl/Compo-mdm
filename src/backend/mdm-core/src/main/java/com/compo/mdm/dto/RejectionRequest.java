package com.compo.mdm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RejectionRequest {
    
    @NotBlank(message = "Комментарий обязателен при отклонении")
    @Size(max = 1000, message = "Комментарий не должен превышать 1000 символов")
    private String comment;
}
