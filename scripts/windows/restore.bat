@echo off
rem Double-click to run restore.ps1 (asks for the TV IP address).
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0restore.ps1" %*
pause
