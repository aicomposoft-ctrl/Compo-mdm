package com.compo.mdm.security;

import com.compo.mdm.security.JwtAuthenticationFilter.UserDetails;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

/**
 * Утилитный класс для работы с SecurityContext
 */
public class SecurityUtils {

    /**
     * Получить ID текущего аутентифицированного пользователя
     */
    public static UUID getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getDetails() instanceof UserDetails) {
            return ((UserDetails) authentication.getDetails()).getUserId();
        }
        return null;
    }

    /**
     * Получить ID текущего аутентифицированного пользователя или выбросить исключение
     * Используется в контроллерах, где аутентификация обязательна
     */
    public static UUID getCurrentUserIdOrThrow() {
        UUID userId = getCurrentUserId();
        if (userId == null) {
            throw new IllegalStateException("Пользователь не аутентифицирован");
        }
        return userId;
    }

    /**
     * Получить имя текущего аутентифицированного пользователя
     */
    public static String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null) {
            return authentication.getName();
        }
        return null;
    }

    /**
     * Получить роль текущего аутентифицированного пользователя
     */
    public static String getCurrentUserRole() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getDetails() instanceof UserDetails) {
            return ((UserDetails) authentication.getDetails()).getRole();
        }
        return null;
    }

    /**
     * Проверить, является ли текущий пользователь администратором
     */
    public static boolean isAdmin() {
        return hasRole("ADMIN");
    }

    /**
     * Проверить, имеет ли текущий пользователь указанную роль
     */
    public static boolean hasRole(String role) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null) {
            return authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
        }
        return false;
    }

    /**
     * Проверить, аутентифицирован ли пользователь
     */
    public static boolean isAuthenticated() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.isAuthenticated();
    }

    /**
     * Получить tenant ID текущего пользователя (если есть)
     * TODO: Реализовать получение tenantId из JWT токена
     */
    public static Optional<UUID> getCurrentTenantId() {
        // Пока не реализовано, можно добавить в JWT токен позже
        return Optional.empty();
    }
}
