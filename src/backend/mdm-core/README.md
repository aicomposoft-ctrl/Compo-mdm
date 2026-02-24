# MDM Core Service

Основной сервис MDM системы для управления моделями данных и записями.

## Технологии

- Java 17
- Spring Boot 3.2.0
- PostgreSQL 15
- Flyway (миграции БД)
- Maven

## Запуск локально

### Требования

- Java 17+
- Maven 3.9+
- PostgreSQL 15+ (или Docker)

### Настройка БД

1. Создайте БД:
```sql
CREATE DATABASE mdm_db;
CREATE USER mdm_user WITH PASSWORD 'mdm_password';
GRANT ALL PRIVILEGES ON DATABASE mdm_db TO mdm_user;
```

2. Или используйте Docker Compose:
```bash
docker-compose up -d postgres
```

### Запуск приложения

```bash
mvn spring-boot:run
```

Или с профилем dev:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

## API

После запуска приложение доступно по адресу: http://localhost:8080

- Health check: http://localhost:8080/actuator/health
- Metrics: http://localhost:8080/actuator/metrics

## Структура проекта

```
src/main/java/com/compo/mdm/
├── MdmCoreApplication.java
├── config/          # Конфигурации
├── controller/      # REST контроллеры
├── service/         # Бизнес-логика
├── repository/      # Репозитории JPA
├── entity/          # Entity классы
├── dto/             # Data Transfer Objects
└── exception/       # Обработка исключений
```

## Миграции БД

Миграции находятся в `src/main/resources/db/migration/`

При запуске приложения Flyway автоматически применит все миграции.

---

**Версия**: 1.0.0-SNAPSHOT
