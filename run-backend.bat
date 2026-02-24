@echo off
cd /d %~dp0
cd src\backend\mdm-core
set SPRING_PROFILES_ACTIVE=local
echo Starting backend with profile: %SPRING_PROFILES_ACTIVE%
echo Working directory: %CD%
..\..\..\apache-maven-3.9.12\bin\mvn.cmd spring-boot:run -Dspring-boot.run.profiles=local
pause
