# Compo AI-Powered MDM - Master Data Management Platform

Современная MDM-система с поддержкой AI/ML для централизованного управления мастер-данными, разрабатываемая с нуля по методологии SPARC.

## 📋 Документация

- **[PRD.md](./PRD.md)** - Product Requirements Document (детальное ТЗ)
- **[ARCHITECTURE.md](./ARCHITECTURE.md)** - Архитектура системы
- **[docs/ARCHITECTURE.md](./docs/ARCHITECTURE.md)** - Детальная архитектура текущей реализации
- **[docs/LOW_CODE_VISUAL_EDITOR.md](./docs/LOW_CODE_VISUAL_EDITOR.md)** - Low-Code визуальный редактор моделей
- **[docs/DECISIONS.md](./docs/DECISIONS.md)** - Архитектурные решения (ADR)
- **[docs/TODO_VISUAL_EDITOR.md](./docs/TODO_VISUAL_EDITOR.md)** - План разработки визуального редактора
- **[docs/NEW_CHAT_GUIDE.md](./docs/NEW_CHAT_GUIDE.md)** - Инструкция для нового чата (как продолжить работу)
- **[docs/DEVELOPMENT_PLAN.md](./docs/DEVELOPMENT_PLAN.md)** - План разработки (краткий обзор MVP, спринтов, методологии SPARC)
- **[docs/REMAINING_WORK.md](./docs/REMAINING_WORK.md)** - Что осталось сделать согласно плану MVP
- **[docs/RETROSPECTIVE_FULL.md](./docs/RETROSPECTIVE_FULL.md)** - Полная ретроспектива: RFI vs Реализация, спринты, SPARC
- **[TECH_STACK.md](./TECH_STACK.md)** - Технологический стек
- **[DEVELOPMENT_PROCESS.md](./DEVELOPMENT_PROCESS.md)** - Процесс разработки

## 🎯 Цель проекта

Создание production-ready MDM-системы, поддерживающей:
- **On-Premise** развертывание
- **SaaS** модель (мультитенантность)
- Централизованное управление мастер-данными
- Интеграцию с внешними системами
- Обеспечение качества данных

## 🏗️ Архитектура

Система построена на микросервисной архитектуре:

- **MDM Core Service** - Управление моделями и данными
- **Integration Service** - ETL и интеграции
- **Analytics Service** - Аналитика и отчеты
- **Auth Service** - Аутентификация и авторизация
- **Notification Service** - Уведомления
- **Workflow Service** - Workflow и согласование

## 🛠️ Технологический стек

### Backend
- Java 17+ / Kotlin
- Spring Boot 3.x
- PostgreSQL 15+
- Elasticsearch 8.x
- Redis 7.x
- Apache Kafka

### Frontend
- React 18+
- TypeScript 5.x
- Material-UI
- Vite

### Infrastructure
- Docker
- Kubernetes
- Prometheus + Grafana
- ELK Stack / Loki

## 📁 Структура проекта

```
MDM/
├── sparc/                    # SPARC методология
│   ├── 01-specification/    # Фаза 1: Спецификации
│   ├── 02-pseudocode/       # Фаза 2: Псевдокод
│   ├── 03-architecture/     # Фаза 3: Архитектура
│   ├── 04-refinement/        # Фаза 4: TDD циклы
│   └── 05-completion/        # Фаза 5: Завершение
├── docs/                     # Документация
│   ├── architecture/        # Архитектурные решения
│   └── api/                 # API документация
├── src/                      # Исходный код
│   ├── backend/             # Backend сервисы
│   └── frontend/            # Frontend приложение
└── tests/                   # Тесты
```

## 🚀 Быстрый старт

### Требования

- Java 17+
- Node.js 18+
- Maven 3.9+ (или используйте встроенный в `apache-maven-3.9.12/`)
- PostgreSQL 15+ (или Docker)
- npm или yarn

### Локальная разработка

#### Backend (Windows PowerShell)

```powershell
cd src/backend/mdm-core
$env:SPRING_PROFILES_ACTIVE="local"
..\..\..\apache-maven-3.9.12\bin\mvn.cmd spring-boot:run
```

Или с локальным Maven:
```powershell
cd src/backend/mdm-core
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

Backend будет доступен на `http://localhost:8080`

#### Frontend

```powershell
cd src/frontend/mdm-ui
npm install  # только при первой установке
npm run dev
```

Frontend будет доступен на `http://localhost:3000`

### Настройка БД

1. Создайте БД PostgreSQL:
```sql
CREATE DATABASE mdm_db;
CREATE USER mdm_user WITH PASSWORD 'mdm_password';
GRANT ALL PRIVILEGES ON DATABASE mdm_db TO mdm_user;
```

2. Или используйте Docker Compose:
```bash
docker-compose up -d postgres
```

### Docker Compose (полный стек)

```bash
docker-compose up -d
```

## 📚 Методология SPARC

Разработка ведется по методологии **SPARC**:

1. **Specification** - Детальные требования и спецификации
2. **Pseudocode** - Алгоритмическое проектирование
3. **Architecture** - Проектирование архитектуры
4. **Refinement** - TDD циклы разработки
5. **Completion** - Завершение и документация

Подробнее: [DEVELOPMENT_PROCESS.md](./DEVELOPMENT_PROCESS.md)

## 🧪 Тестирование

```bash
# Backend тесты
cd src/backend
./mvnw test

# Frontend тесты
cd src/frontend
npm test

# E2E тесты
npm run test:e2e
```

## 📊 Мониторинг

- **Metrics**: Prometheus (http://localhost:9090)
- **Dashboards**: Grafana (http://localhost:3000)
- **Logs**: Kibana (http://localhost:5601)
- **Tracing**: Jaeger (http://localhost:16686)

## 🔒 Безопасность

- OAuth2 / JWT аутентификация
- RBAC авторизация
- Шифрование данных (TLS, at rest)
- Аудит всех операций
- Соответствие GDPR

## 📈 Roadmap

### MVP (8 месяцев)
- [x] PRD и архитектура
- [ ] Core MDM функциональность
- [ ] Базовый UI
- [ ] REST API
- [ ] Базовые интеграции

### v1.0
- [ ] Полная функциональность MDM
- [ ] Advanced поиск и фильтрация
- [ ] Workflow и согласование
- [ ] Analytics и отчеты

### v2.0
- [ ] SaaS мультитенантность
- [ ] Advanced интеграции
- [ ] Machine Learning для дедупликации
- [ ] GraphQL API

## 🤝 Вклад в проект

1. Создать issue для обсуждения
2. Создать feature branch
3. Следовать процессу SPARC
4. Написать тесты
5. Создать Pull Request

## 📝 Лицензия

[Указать лицензию]

## 👥 Команда

- **Product Owner**: [Имя]
- **Tech Lead**: [Имя]
- **Architect**: [Имя]

## 📞 Контакты

- **Email**: ishmametov@compo.ru
- **Phone**: +79031221105

---

**Версия**: 1.0  
**Дата**: 2025-01-27
