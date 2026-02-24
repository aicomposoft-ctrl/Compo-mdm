package com.compo.mdm.config;

import com.compo.mdm.repository.ModelRepository;
import com.compo.mdm.service.RfiMockDataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * При старте с профилем "local" вызывает загрузку мок-данных RFI (если их ещё нет).
 */
@Component
@Profile("local")
@Order(100)
@RequiredArgsConstructor
@Slf4j
public class RfiMockDataLoader implements CommandLineRunner {

    private final ModelRepository modelRepository;
    private final RfiMockDataService rfiMockDataService;

    @Value("${mdm.rfi-mock-data.enabled:true}")
    private boolean enabled;

    @Override
    public void run(String... args) {
        if (!enabled) {
            log.info("RfiMockDataLoader: disabled by config");
            return;
        }
        if (modelRepository.findByName("Продукт").isPresent()) {
            log.info("RfiMockDataLoader: RFI mock data already present, skipping");
            return;
        }
        String result = rfiMockDataService.loadRfiMockDataIfAbsent();
        log.info("RfiMockDataLoader: {}", result);
    }
}
