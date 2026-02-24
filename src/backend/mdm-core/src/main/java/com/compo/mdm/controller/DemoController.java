package com.compo.mdm.controller;

import com.compo.mdm.repository.UserRepository;
import com.compo.mdm.service.RfiMockDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Endpoint для загрузки демо-данных RFI (доступен только при профиле "local").
 */
@RestController
@RequestMapping("/api/v1/demo")
@RequiredArgsConstructor
@Slf4j
@Profile("local")
@Tag(name = "Demo", description = "Загрузка демо-данных (только профиль local)")
public class DemoController {

    private final RfiMockDataService rfiMockDataService;
    private final UserRepository userRepository;

    @Operation(summary = "Проверить наличие пользователя admin", description = "Для отладки логина. Только профиль local.")
    @GetMapping("/check-admin")
    public ResponseEntity<Map<String, Object>> checkAdmin() {
        boolean exists = userRepository.existsByUsername("admin");
        return ResponseEntity.ok(Map.of(
                "adminExists", exists,
                "message", exists ? "Пользователь admin существует. Логин admin / admin должен работать." : "Пользователь admin не найден. Перезапустите backend с профилем local и подождите полной загрузки."
        ));
    }

    @Operation(summary = "Загрузить демо-данные RFI", description = "Создаёт модели, записи и таксономии для примеров из RFI. Работает только при профиле local.")
    @ApiResponse(responseCode = "200", description = "Результат загрузки (успех или сообщение)")
    @PostMapping("/load-rfi")
    public ResponseEntity<Map<String, String>> loadRfiMockData() {
        String message = rfiMockDataService.loadRfiMockDataIfAbsent();
        return ResponseEntity.ok(Map.of("message", message));
    }
}
