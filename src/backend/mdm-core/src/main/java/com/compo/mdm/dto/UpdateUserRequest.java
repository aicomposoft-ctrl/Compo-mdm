package com.compo.mdm.dto;

import com.compo.mdm.entity.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateUserRequest {

    @Size(min = 3, max = 100, message = "Имя пользователя должно быть от 3 до 100 символов")
    private String username;

    @Size(min = 6, message = "Пароль должен содержать минимум 6 символов")
    private String password;

    @Email(message = "Email должен быть валидным")
    private String email;

    private UserRole role;

    private Boolean enabled;
}
