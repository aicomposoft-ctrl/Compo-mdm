package com.compo.mdm.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateRoleDelegationRequest {
    
    @NotNull(message = "ID получателя делегирования обязателен")
    private UUID delegateeId;
    
    @NotNull(message = "ID роли обязателен")
    private UUID roleId;
    
    @NotNull(message = "Дата начала обязательна")
    private LocalDateTime startDate;
    
    @NotNull(message = "Дата окончания обязательна")
    private LocalDateTime endDate;
}
