@echo off
rem Double-click to run debloat.ps1 (asks for the TV IP address).
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0debloat.ps1" %*
pause
