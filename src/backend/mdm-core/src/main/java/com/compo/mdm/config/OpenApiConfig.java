package com.compo.mdm.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI mdmOpenAPI() {
        Server localServer = new Server();
        localServer.setUrl("http://localhost:8080");
        localServer.setDescription("Локальный сервер разработки");

        Server productionServer = new Server();
        productionServer.setUrl("https://api.mdm.example.com");
        productionServer.setDescription("Production сервер");

        Contact contact = new Contact();
        contact.setName("MDM Team");
        contact.setEmail("mdm@compo.ru");

        License license = new License()
                .name("Proprietary")
                .url("https://compo.ru/license");

        Info info = new Info()
                .title("MDM Core Service API")
                .version("1.0.0-SNAPSHOT")
                .description("""
                        Master Data Management (MDM) Core Service API
                        
                        Этот API предоставляет функциональность для управления мастер-данными:
                        - Управление моделями данных
                        - Управление записями
                        - Таксономии и классификация
                        - Иерархии записей
                        - Версионирование
                        - Импорт/экспорт данных
                        
                        ## Аутентификация
                        В текущей версии MVP аутентификация не реализована. Используйте заголовок `X-User-Id` для передачи идентификатора пользователя (опционально).
                        
                        ## Версионирование API
                        API использует версионирование через путь: `/api/v1/`
                        """)
                .contact(contact)
                .license(license);

        return new OpenAPI()
                .info(info)
                .servers(List.of(localServer, productionServer));
    }
}
