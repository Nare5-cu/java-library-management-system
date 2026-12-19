@echo off
cd /d "%~dp0src"
javac Main.java
if errorlevel 1 pause & exit /b 1
java Main
pause
