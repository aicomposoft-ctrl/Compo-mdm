@echo off
REM Скрипт для локального запуска MDM проекта (Windows Batch)
REM Использует H2 базу данных (не требует Docker)

echo ========================================
echo Запуск MDM Core Service локально
echo ========================================
echo.

REM Проверка Maven
echo Проверка Maven...
mvn --version >nul 2>&1
if %errorlevel% neq 0 (
    echo ОШИБКА: Maven не найден!
    echo.
    echo Установите Maven:
    echo 1. Скачайте с https://maven.apache.org/download.cgi
    echo 2. Распакуйте и добавьте в PATH
    echo 3. Или используйте: choco install maven
    pause
    exit /b 1
)

echo Maven найден!
echo.

cd src\backend\mdm-core

echo Запуск приложения с профилем 'local' (H2 база данных)...
echo Приложение будет доступно по адресу: http://localhost:8080
echo H2 Console: http://localhost:8080/h2-console
echo.

REM Запуск с профилем local
mvn spring-boot:run -Dspring-boot.run.profiles=local

pause
