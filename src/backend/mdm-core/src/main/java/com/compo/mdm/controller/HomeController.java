package com.compo.mdm.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@Slf4j
public class HomeController {

    @GetMapping("/")
    public ResponseEntity<Map<String, Object>> home() {
        Map<String, Object> response = new HashMap<>();
        response.put("service", "MDM Core Service");
        response.put("version", "1.0.0-SNAPSHOT");
        response.put("status", "UP");
        response.put("endpoints", Map.of(
            "health", "/actuator/health",
            "models", "/api/v1/models",
            "h2-console", "/h2-console"
        ));
        return ResponseEntity.ok(response);
    }
}
