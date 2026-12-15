@echo off
setlocal
cd /d "%~dp0.."
title Gunny - Build Java 640x360 Release
where py >nul 2>nul
if errorlevel 1 (
    python "%~dp0build_640x360_release.py" %*
) else (
    py -3 "%~dp0build_640x360_release.py" %*
)
set "BUILD_EXIT=%ERRORLEVEL%"
if not "%BUILD_EXIT%"=="0" echo [ERROR] 640x360 build or publish failed.
if "%~1"=="" pause
exit /b %BUILD_EXIT%
