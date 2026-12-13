@echo off
setlocal
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0client\symbian\offline\Test-PC.ps1" %*
if errorlevel 1 (
    pause
    exit /b 1
)
endlocal
exit /b 0
