# Скрипт для запуска с локальным Maven из папки проекта
# Использует Maven из apache-maven-3.9.12/

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Запуск MDM Core Service с локальным Maven" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

$mavenPath = Join-Path (Get-Location) "apache-maven-3.9.12\bin\mvn.cmd"

if (-not (Test-Path $mavenPath)) {
    Write-Host "ОШИБКА: Maven не найден по пути: $mavenPath" -ForegroundColor Red
    Write-Host "Убедитесь, что папка apache-maven-3.9.12 находится в корне проекта" -ForegroundColor Yellow
    exit 1
}

Write-Host "Проверка Maven..." -ForegroundColor Yellow
& $mavenPath --version
if ($LASTEXITCODE -ne 0) {
    Write-Host "ОШИБКА: Maven не работает!" -ForegroundColor Red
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

# Запуск с профилем local используя локальный Maven
& $mavenPath spring-boot:run "-Dspring-boot.run.profiles=local"
