# Руководство по установке и запуску

## ✅ Проверка окружения

### Java
✅ **Установлена**: OpenJDK 17.0.17

### Maven
❌ **Не установлен** или не в PATH

## Установка Maven

### Вариант 1: Через Chocolatey (рекомендуется для Windows)

1. Установите Chocolatey (если еще не установлен):
   ```powershell
   Set-ExecutionPolicy Bypass -Scope Process -Force; [System.Net.ServicePointManager]::SecurityProtocol = [System.Net.ServicePointManager]::SecurityProtocol -bor 3072; iex ((New-Object System.Net.WebClient).DownloadString('https://community.chocolatey.org/install.ps1'))
   ```

2. Установите Maven:
   ```powershell
   choco install maven
   ```

3. Перезапустите терминал и проверьте:
   ```powershell
   mvn --version
   ```

### Вариант 2: Ручная установка

1. Скачайте Maven: https://maven.apache.org/download.cgi
   - Выберите: `apache-maven-3.9.x-bin.zip`

2. Распакуйте в `C:\Program Files\Apache\maven`

3. Добавьте в PATH:
   - Откройте "Переменные среды"
   - Добавьте `C:\Program Files\Apache\maven\bin` в PATH

4. Перезапустите терминал и проверьте:
   ```powershell
   mvn --version
   ```

### Вариант 3: Через IntelliJ IDEA / Eclipse

Если используете IDE, Maven может быть встроен:
- IntelliJ IDEA: File → Settings → Build Tools → Maven
- Eclipse: Window → Preferences → Maven

## Запуск проекта

После установки Maven:

### Способ 1: Через скрипт (рекомендуется)

**PowerShell:**
```powershell
.\start-local.ps1
```

**CMD:**
```cmd
start-local.bat
```

### Способ 2: Вручную

```powershell
cd src\backend\mdm-core
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

## Проверка работы

После запуска откройте в браузере:

- **Приложение**: http://localhost:8080
- **Health check**: http://localhost:8080/actuator/health
- **H2 Console**: http://localhost:8080/h2-console
  - JDBC URL: `jdbc:h2:mem:mdm_db`
  - Username: `sa`
  - Password: (оставьте пустым)

## Тестирование API

### Создание модели через PowerShell:

```powershell
$body = @{
    name = "Product"
    description = "Product catalog"
    attributes = @(
        @{
            name = "name"
            type = "STRING"
            required = $true
        },
        @{
            name = "price"
            type = "FLOAT"
            required = $true
            unit = "RUB"
        }
    )
} | ConvertTo-Json -Depth 10

Invoke-RestMethod -Uri "http://localhost:8080/api/v1/models" `
    -Method POST `
    -ContentType "application/json" `
    -Headers @{"X-User-Id" = "123e4567-e89b-12d3-a456-426614174000"} `
    -Body $body
```

### Получение всех моделей:

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/models" -Method GET
```

## Альтернатива: Использование IDE

Если Maven установить проблематично, можно использовать IDE:

### IntelliJ IDEA:
1. Откройте проект: `File → Open → src/backend/mdm-core`
2. Дождитесь индексации Maven
3. Найдите `MdmCoreApplication.java`
4. Правой кнопкой → `Run 'MdmCoreApplication'`
5. В конфигурации запуска добавьте: `--spring.profiles.active=local`

### Eclipse:
1. Импортируйте проект: `File → Import → Existing Maven Projects`
2. Выберите `src/backend/mdm-core`
3. Найдите `MdmCoreApplication.java`
4. Правой кнопкой → `Run As → Java Application`
5. В аргументах VM добавьте: `-Dspring.profiles.active=local`

---

**Нужна помощь?** Создайте issue в репозитории проекта.
