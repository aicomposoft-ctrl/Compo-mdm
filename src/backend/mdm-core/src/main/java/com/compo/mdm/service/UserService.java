package com.compo.mdm.service;

import com.compo.mdm.dto.CreateUserRequest;
import com.compo.mdm.dto.UpdateUserRequest;
import com.compo.mdm.dto.UserResponse;
import com.compo.mdm.entity.User;
import com.compo.mdm.entity.UserRole;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        log.debug("Getting all users");
        return userRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(UUID id) {
        log.debug("Getting user by id: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден: " + id));
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserByUsername(String username) {
        log.debug("Getting user by username: {}", username);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден: " + username));
        return toResponse(user);
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        log.debug("Creating user: {}", request.getUsername());

        // Проверка уникальности username
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ValidationException("Пользователь с именем '" + request.getUsername() + "' уже существует");
        }

        // Проверка уникальности email
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ValidationException("Пользователь с email '" + request.getEmail() + "' уже существует");
        }

        User user = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .role(request.getRole() != null ? request.getRole() : UserRole.USER)
                .enabled(true)
                .build();

        user = userRepository.save(user);
        log.info("User created: {}", user.getUsername());
        return toResponse(user);
    }

    @Transactional
    public UserResponse updateUser(UUID id, UpdateUserRequest request) {
        log.debug("Updating user: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден: " + id));

        // Проверка уникальности username, если изменяется
        if (request.getUsername() != null && !request.getUsername().equals(user.getUsername())) {
            if (userRepository.existsByUsername(request.getUsername())) {
                throw new ValidationException("Пользователь с именем '" + request.getUsername() + "' уже существует");
            }
            user.setUsername(request.getUsername());
        }

        // Проверка уникальности email, если изменяется
        if (request.getEmail() != null && !request.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail())) {
                throw new ValidationException("Пользователь с email '" + request.getEmail() + "' уже существует");
            }
            user.setEmail(request.getEmail());
        }

        // Обновление пароля, если указан
        if (request.getPassword() != null && !request.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }

        // Обновление роли
        if (request.getRole() != null) {
            user.setRole(request.getRole());
        }

        // Обновление статуса
        if (request.getEnabled() != null) {
            user.setEnabled(request.getEnabled());
        }

        user = userRepository.save(user);
        log.info("User updated: {}", user.getUsername());
        return toResponse(user);
    }

    @Transactional
    public void deleteUser(UUID id) {
        log.debug("Deleting user: {}", id);
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("Пользователь не найден: " + id);
        }
        userRepository.deleteById(id);
        log.info("User deleted: {}", id);
    }

    @Transactional
    public void updateLastLogin(UUID userId) {
        log.debug("Updating last login for user: {}", userId);
        userRepository.findById(userId).ifPresent(user -> {
            user.setLastLogin(LocalDateTime.now());
            userRepository.save(user);
        });
    }

    @Transactional(readOnly = true)
    public User authenticateUser(String usernameOrEmail, String password) {
        log.info("Authenticating user: {}", usernameOrEmail);

        // Сначала пробуем найти по username, затем по email
        User user = userRepository.findByUsername(usernameOrEmail)
                .or(() -> userRepository.findByEmail(usernameOrEmail))
                .orElseThrow(() -> {
                    log.warn("User not found: {}", usernameOrEmail);
                    return new ValidationException("Неверный логин или пароль");
                });

        log.debug("User found: {}, enabled: {}, role: {}", user.getUsername(), user.getEnabled(), user.getRole());

        if (!user.getEnabled()) {
            log.warn("User is disabled: {}", usernameOrEmail);
            throw new ValidationException("Пользователь заблокирован");
        }

        boolean passwordMatches = passwordEncoder.matches(password, user.getPassword());
        log.debug("Password matches: {}", passwordMatches);
        
        if (!passwordMatches) {
            log.warn("Password mismatch for user: {}", usernameOrEmail);
            throw new ValidationException("Неверный логин или пароль");
        }

        log.info("User authenticated successfully: {}", usernameOrEmail);
        return user;
    }

    private UserResponse toResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .role(user.getRole())
                .enabled(user.getEnabled())
                .tenantId(user.getTenantId())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .lastLogin(user.getLastLogin())
                .build();
    }
}
