package com.compo.mdm.controller;

import com.compo.mdm.dto.CreateUserRequest;
import com.compo.mdm.dto.UpdateUserRequest;
import com.compo.mdm.entity.User;
import com.compo.mdm.entity.UserRole;
import com.compo.mdm.repository.UserRepository;
import com.compo.mdm.security.JwtTokenProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureWebMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureWebMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("UserController Integration Tests")
class UserControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;
    private User testUser;
    private User adminUser;
    private String adminToken;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        userRepository.deleteAll();

        // Создаем тестового пользователя
        testUser = User.builder()
                .id(UUID.randomUUID())
                .username("testuser")
                .email("test@example.com")
                .password("encodedPassword")
                .role(UserRole.USER)
                .enabled(true)
                .build();
        testUser = userRepository.save(testUser);

        // Создаем администратора
        adminUser = User.builder()
                .id(UUID.randomUUID())
                .username("admin")
                .email("admin@example.com")
                .password("encodedPassword")
                .role(UserRole.ADMIN)
                .enabled(true)
                .build();
        adminUser = userRepository.save(adminUser);

        // Создаем JWT токен для администратора
        adminToken = jwtTokenProvider.createToken(adminUser.getId(), adminUser.getUsername(), adminUser.getRole().name());
    }

    @Test
    @DisplayName("GET /api/v1/users - должен вернуть список всех пользователей (только для ADMIN)")
    @WithMockUser(roles = "ADMIN")
    void shouldGetAllUsers() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));
    }

    @Test
    @DisplayName("GET /api/v1/users/{id} - должен вернуть пользователя по ID (только для ADMIN)")
    @WithMockUser(roles = "ADMIN")
    void shouldGetUserById() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/v1/users/" + testUser.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(testUser.getId().toString()))
                .andExpect(jsonPath("$.username").value("testuser"))
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    @DisplayName("GET /api/v1/users/{id} - должен вернуть 404 для несуществующего пользователя")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn404ForNonExistentUser() throws Exception {
        // Given
        UUID nonExistentId = UUID.randomUUID();

        // When & Then
        mockMvc.perform(get("/api/v1/users/" + nonExistentId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /api/v1/users - должен создать нового пользователя (только для ADMIN)")
    @WithMockUser(roles = "ADMIN")
    void shouldCreateUser() throws Exception {
        // Given
        CreateUserRequest request = new CreateUserRequest();
        request.setUsername("newuser");
        request.setEmail("newuser@example.com");
        request.setPassword("password123");
        request.setRole(UserRole.USER);

        // When & Then
        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + adminToken)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.username").value("newuser"))
                .andExpect(jsonPath("$.email").value("newuser@example.com"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    @DisplayName("POST /api/v1/users - должен вернуть 400 при дубликате username")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn400ForDuplicateUsername() throws Exception {
        // Given
        CreateUserRequest request = new CreateUserRequest();
        request.setUsername("testuser"); // Уже существует
        request.setEmail("newemail@example.com");
        request.setPassword("password123");
        request.setRole(UserRole.USER);

        // When & Then
        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + adminToken)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/v1/users - должен вернуть 400 при дубликате email")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn400ForDuplicateEmail() throws Exception {
        // Given
        CreateUserRequest request = new CreateUserRequest();
        request.setUsername("newuser");
        request.setEmail("test@example.com"); // Уже существует
        request.setPassword("password123");
        request.setRole(UserRole.USER);

        // When & Then
        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + adminToken)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/v1/users - должен вернуть 400 при невалидных данных")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn400ForInvalidData() throws Exception {
        // Given
        CreateUserRequest request = new CreateUserRequest();
        request.setUsername("ab"); // Слишком короткое
        request.setEmail("invalid-email"); // Невалидный email
        request.setPassword("123"); // Слишком короткий пароль

        // When & Then
        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + adminToken)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT /api/v1/users/{id} - должен обновить пользователя (только для ADMIN)")
    @WithMockUser(roles = "ADMIN")
    void shouldUpdateUser() throws Exception {
        // Given
        UpdateUserRequest request = new UpdateUserRequest();
        request.setUsername("updateduser");
        request.setEmail("updated@example.com");
        request.setRole(UserRole.ADMIN);

        // When & Then
        mockMvc.perform(put("/api/v1/users/" + testUser.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + adminToken)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(testUser.getId().toString()))
                .andExpect(jsonPath("$.username").value("updateduser"))
                .andExpect(jsonPath("$.email").value("updated@example.com"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    @DisplayName("PUT /api/v1/users/{id} - должен вернуть 404 для несуществующего пользователя")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn404WhenUpdatingNonExistentUser() throws Exception {
        // Given
        UUID nonExistentId = UUID.randomUUID();
        UpdateUserRequest request = new UpdateUserRequest();
        request.setUsername("updateduser");

        // When & Then
        mockMvc.perform(put("/api/v1/users/" + nonExistentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + adminToken)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE /api/v1/users/{id} - должен удалить пользователя (только для ADMIN)")
    @WithMockUser(roles = "ADMIN")
    void shouldDeleteUser() throws Exception {
        // When & Then
        mockMvc.perform(delete("/api/v1/users/" + testUser.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // Проверяем, что пользователь удален
        mockMvc.perform(get("/api/v1/users/" + testUser.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE /api/v1/users/{id} - должен вернуть 404 для несуществующего пользователя")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn404WhenDeletingNonExistentUser() throws Exception {
        // Given
        UUID nonExistentId = UUID.randomUUID();

        // When & Then
        mockMvc.perform(delete("/api/v1/users/" + nonExistentId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /api/v1/users - должен вернуть 403 для не-ADMIN пользователя")
    @WithMockUser(roles = "USER")
    void shouldReturn403ForNonAdminUser() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());
    }
}
