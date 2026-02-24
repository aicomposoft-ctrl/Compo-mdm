@echo off
REM Скрипт для запуска с локальным Maven из папки проекта
REM Использует Maven из apache-maven-3.9.12/

echo ========================================
echo Запуск MDM Core Service с локальным Maven
echo ========================================
echo.

cd /d %~dp0
set MAVEN_PATH=%CD%\apache-maven-3.9.12\bin\mvn.cmd

if not exist "%MAVEN_PATH%" (
    echo ОШИБКА: Maven не найден по пути: %MAVEN_PATH%
    echo Убедитесь, что папка apache-maven-3.9.12 находится в корне проекта
    pause
    exit /b 1
)

echo Проверка Maven...
call "%MAVEN_PATH%" --version
if %errorlevel% neq 0 (
    echo ОШИБКА: Maven не работает!
    pause
    exit /b 1
)

echo.
echo Переход в директорию проекта...
cd src\backend\mdm-core

echo.
echo Запуск приложения с профилем 'local' (H2 база данных)...
echo Приложение будет доступно по адресу: http://localhost:8080
echo H2 Console: http://localhost:8080/h2-console
echo.

REM Запуск с профилем local используя локальный Maven
call "%MAVEN_PATH%" spring-boot:run "-Dspring-boot.run.profiles=local"

pause
