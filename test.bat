@echo off
setlocal
if "%~1"=="" goto gui
if /I "%~1"=="e72" if "%~2"=="" goto gui
if /I "%~1"=="e6" if "%~2"=="" goto gui
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0client\symbian\offline\Test-PC.ps1" %*
if errorlevel 1 (
    pause
    exit /b 1
)
exit /b 0
:gui
python "%~dp0client\symbian\offline\pc_test_launcher.py" %*
if errorlevel 1 pause
