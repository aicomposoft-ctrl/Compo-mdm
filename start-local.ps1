# Скрипт для локального запуска MDM проекта
# Использует H2 базу данных (не требует Docker)

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Запуск MDM Core Service локально" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Проверка Maven
Write-Host "Проверка Maven..." -ForegroundColor Yellow
try {
    $mvnVersion = mvn --version 2>&1
    Write-Host "Maven найден!" -ForegroundColor Green
    Write-Host $mvnVersion[0] -ForegroundColor Gray
} catch {
    Write-Host "ОШИБКА: Maven не найден!" -ForegroundColor Red
    Write-Host ""
    Write-Host "Установите Maven:" -ForegroundColor Yellow
    Write-Host "1. Скачайте с https://maven.apache.org/download.cgi" -ForegroundColor White
    Write-Host "2. Распакуйте и добавьте в PATH" -ForegroundColor White
    Write-Host "3. Или используйте: choco install maven" -ForegroundColor White
    exit 1
}

Write-Host ""
Write-Host "Переход в директорию проекта..." -ForegroundColor Yellow
Set-Location "src\backend\mdm-core"

Write-Host ""
Write-Host "Запуск приложения с профилем 'local' (H2 база данных)..." -ForegroundColor Yellow
Write-Host "Приложение будет доступно по адресу: http://localhost:8080" -ForegroundColor Green
Write-Host "H2 Console: http://localhost:8080/h2-console" -ForegroundColor Green
Write-Host ""

# Запуск с профилем local
mvn spring-boot:run -Dspring-boot.run.profiles=local
