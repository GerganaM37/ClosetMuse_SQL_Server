@echo off
cd /d "%~dp0"
echo Building ClosetMuse...
mvn clean compile
if errorlevel 1 pause & exit /b 1
echo Starting ClosetMuse...
mvn exec:java
pause
