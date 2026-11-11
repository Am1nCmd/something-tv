@echo off
rem Double-click to run setup.ps1 (asks for the TV IP address).
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0setup.ps1" %*
pause
