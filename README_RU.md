# MDM System - Система управления мастер-данными

## 🚀 Быстрый старт

### Текущий статус

✅ **Java 17** - установлена  
❌ **Maven** - требуется установка  
❌ **Docker** - не запущен (опционально)

### Следующие шаги

1. **Установите Maven** (см. [INSTALL_GUIDE.md](./INSTALL_GUIDE.md))

2. **Запустите проект:**
   ```powershell
   .\start-local.ps1
   ```

3. **Откройте в браузере:**
   - http://localhost:8080/actuator/health

## 📚 Документация

- [QUICK_START.md](./QUICK_START.md) - Быстрый старт
- [INSTALL_GUIDE.md](./INSTALL_GUIDE.md) - Руководство по установке
- [DEVELOPMENT_STATUS.md](./DEVELOPMENT_STATUS.md) - Статус разработки
- [PRD.md](./PRD.md) - Product Requirements Document
- [ARCHITECTURE.md](./ARCHITECTURE.md) - Архитектура системы
- [MVP_PLAN.md](./MVP_PLAN.md) - План MVP

## 🏗️ Структура проекта

```
MDM/
├── src/backend/mdm-core/     # Spring Boot приложение
├── sparc/                    # Спецификации (SPARC методология)
├── docs/                     # Документация
└── docker-compose.yml        # Docker конфигурация
```

## 🛠️ Технологии

- Java 17
- Spring Boot 3.2.0
- PostgreSQL 15 / H2 (для разработки)
- Maven
- Docker

## 📝 API Endpoints

- `POST /api/v1/models` - Создание модели
- `GET /api/v1/models/{id}` - Получение модели
- `GET /api/v1/models` - Список всех моделей

## 🔧 Разработка

См. [DEVELOPMENT_PROCESS.md](./DEVELOPMENT_PROCESS.md) для деталей процесса разработки.

---

**Версия**: 1.0.0-SNAPSHOT
