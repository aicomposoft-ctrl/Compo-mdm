package com.compo.mdm.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ApprovalRequest {
    
    @Size(max = 1000, message = "Комментарий не должен превышать 1000 символов")
    private String comment;
}
