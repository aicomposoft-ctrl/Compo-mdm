package com.compo.mdm.service;

import com.compo.mdm.dto.CreateUserRequest;
import com.compo.mdm.entity.User;
import com.compo.mdm.entity.UserRole;
import com.compo.mdm.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("UserService Unit Tests")
class UserServiceTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Должен создать пользователя")
    void shouldCreateUser() {
        // Given
        CreateUserRequest request = new CreateUserRequest();
        request.setUsername("testuser");
        request.setEmail("test@example.com");
        request.setPassword("password123");
        request.setRole(UserRole.USER);

        // When
        var response = userService.createUser(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getUsername()).isEqualTo("testuser");
        assertThat(response.getEmail()).isEqualTo("test@example.com");
        assertThat(response.getRole()).isEqualTo(UserRole.USER);
    }

    @Test
    @DisplayName("Должен получить пользователя по ID")
    void shouldGetUserById() {
        // Given
        CreateUserRequest request = new CreateUserRequest();
        request.setUsername("testuser2");
        request.setEmail("test2@example.com");
        request.setPassword("password123");
        request.setRole(UserRole.USER);
        var created = userService.createUser(request);

        // When
        var found = userService.getUserById(created.getId());

        // Then
        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(created.getId());
        assertThat(found.getUsername()).isEqualTo("testuser");
    }

    @Test
    @DisplayName("Должен аутентифицировать пользователя с правильным паролем")
    void shouldAuthenticateUserWithCorrectPassword() {
        // Given
        CreateUserRequest request = new CreateUserRequest();
        request.setUsername("testuser");
        request.setEmail("test@example.com");
        request.setPassword("password123");
        request.setRole(UserRole.USER);
        userService.createUser(request);

        // When
        var user = userService.authenticateUser("testuser", "password123");

        // Then
        assertThat(user).isNotNull();
        assertThat(user.getUsername()).isEqualTo("testuser");
    }

    @Test
    @DisplayName("Должен выбросить исключение при неверном пароле")
    void shouldThrowExceptionOnWrongPassword() {
        // Given
        CreateUserRequest request = new CreateUserRequest();
        request.setUsername("testuser");
        request.setEmail("test@example.com");
        request.setPassword("password123");
        request.setRole(UserRole.USER);
        userService.createUser(request);

        // When & Then
        assertThatThrownBy(() -> userService.authenticateUser("testuser", "wrongpassword"))
                .isInstanceOf(com.compo.mdm.exception.ValidationException.class)
                .hasMessageContaining("Неверный логин или пароль");
    }
}
