# Скрипт для запуска backend с профилем local
$env:SPRING_PROFILES_ACTIVE = "local"
Set-Location $PSScriptRoot\src\backend\mdm-core
Write-Host "Starting backend with profile: $env:SPRING_PROFILES_ACTIVE" -ForegroundColor Green
Write-Host "Working directory: $(Get-Location)" -ForegroundColor Yellow
..\..\..\apache-maven-3.9.12\bin\mvn.cmd spring-boot:run
