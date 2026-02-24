# Быстрый старт MDM проекта

## Вариант 1: Локальный запуск с H2 (без Docker) ⚡

Самый простой способ для быстрого тестирования.

### Требования
- Java 17+
- Maven 3.9+

### Шаги

1. **Проверьте установку Java и Maven:**
   ```powershell
   java -version
   mvn --version
   ```

2. **Запустите приложение:**
   
   **Windows PowerShell:**
   ```powershell
   .\start-local.ps1
   ```
   
   **Windows CMD:**
   ```cmd
   start-local.bat
   ```
   
   **Или вручную:**
   ```powershell
   cd src\backend\mdm-core
   mvn spring-boot:run -Dspring-boot.run.profiles=local
   ```

3. **Проверьте работу:**
   - Приложение: http://localhost:8080
   - Health check: http://localhost:8080/actuator/health
   - H2 Console: http://localhost:8080/h2-console
     - JDBC URL: `jdbc:h2:mem:mdm_db`
     - Username: `sa`
     - Password: (пусто)

## Вариант 2: Запуск с PostgreSQL через Docker 🐳

Для production-like окружения.

### Требования
- Docker Desktop
- Java 17+
- Maven 3.9+

### Шаги

1. **Запустите PostgreSQL:**
   ```powershell
   docker-compose up -d postgres
   ```

2. **Дождитесь готовности БД (10-15 секунд)**

3. **Запустите приложение:**
   ```powershell
   cd src\backend\mdm-core
   mvn spring-boot:run
   ```

4. **Проверьте работу:**
   - Приложение: http://localhost:8080
   - Health check: http://localhost:8080/actuator/health

## Вариант 3: Полный Docker Compose 🐳

Запуск всего стека через Docker.

### Шаги

1. **Соберите образ приложения:**
   ```powershell
   cd src\backend\mdm-core
   mvn clean package -DskipTests
   ```

2. **Запустите все сервисы:**
   ```powershell
   docker-compose up
   ```

## Тестирование API

После запуска приложения можно протестировать API:

### Создание модели
```bash
curl -X POST http://localhost:8080/api/v1/models \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 123e4567-e89b-12d3-a456-426614174000" \
  -d '{
    "name": "Product",
    "description": "Product catalog",
    "attributes": [
      {
        "name": "name",
        "type": "STRING",
        "required": true
      },
      {
        "name": "price",
        "type": "FLOAT",
        "required": true,
        "unit": "RUB"
      }
    ]
  }'
```

### Получение всех моделей
```bash
curl http://localhost:8080/api/v1/models
```

### Получение модели по ID
```bash
curl http://localhost:8080/api/v1/models/{model-id}
```

## Устранение проблем

### Maven не найден
- Установите Maven: https://maven.apache.org/download.cgi
- Или через Chocolatey: `choco install maven`
- Добавьте Maven в PATH

### Docker не запускается
- Убедитесь, что Docker Desktop запущен
- Используйте вариант 1 (H2) для локальной разработки

### Порт 8080 занят
- Измените порт в `application-local.yml`:
  ```yaml
  server:
    port: 8081
  ```

### Ошибки компиляции
- Очистите проект: `mvn clean`
- Пересоберите: `mvn compile`

## Следующие шаги

1. Изучите API документацию
2. Запустите тесты: `mvn test`
3. Изучите структуру проекта в `src/backend/mdm-core/README.md`

---

**Версия**: 1.0.0-SNAPSHOT
