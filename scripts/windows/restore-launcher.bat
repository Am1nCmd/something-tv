@echo off
rem Double-click to run restore-launcher.ps1 (asks for the TV IP address).
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0restore-launcher.ps1" %*
pause
