@echo off
cd /d "%~dp0"
java -jar restaurant.jar
if errorlevel 1 pause
