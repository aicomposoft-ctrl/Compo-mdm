package com.compo.mdm.controller;

import com.compo.mdm.dto.LoginRequest;
import com.compo.mdm.dto.LoginResponse;
import com.compo.mdm.entity.User;
import com.compo.mdm.security.JwtTokenProvider;
import com.compo.mdm.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final JwtTokenProvider tokenProvider;
    private final UserService userService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        log.info("POST /api/v1/auth/login - user={}", request.getUsername());

        try {
            log.debug("Attempting to authenticate user: {}", request.getUsername());
            User user = userService.authenticateUser(request.getUsername(), request.getPassword());
            log.debug("User authenticated successfully: {}", user.getUsername());
            
            if (user.getRole() == null) {
                log.error("User {} has null role", user.getUsername());
                return ResponseEntity.status(500).body(Map.of("error", "User role is not set. Please contact administrator."));
            }
            
            String token = tokenProvider.createToken(user.getId(), user.getUsername(), user.getRole().name());
            log.debug("Token generated for user: {}", user.getUsername());
            
            // Обновляем время последнего входа
            userService.updateLastLogin(user.getId());
            
            log.info("Login successful for user: {}", user.getUsername());
            return ResponseEntity.ok(new LoginResponse(token, user.getId(), user.getUsername(), user.getRole()));
        } catch (com.compo.mdm.exception.ValidationException e) {
            log.warn("Login failed for user: {} - Validation error: {}", request.getUsername(), e.getMessage());
            return ResponseEntity.status(401).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Login failed for user: {} - Error: {}", request.getUsername(), e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("error", "Internal server error: " + e.getMessage()));
        }
    }
}

