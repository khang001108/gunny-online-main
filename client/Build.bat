@echo off
setlocal
title Gunny - Build JAR and SISX E6/E72
cd /d "%~dp0.."
where py >nul 2>nul
if errorlevel 1 (
    python client\build_all.py %*
) else (
    py -3 client\build_all.py %*
)
set "BUILD_EXIT=%ERRORLEVEL%"
if not "%BUILD_EXIT%"=="0" (
    echo.
    echo [ERROR] Build failed. See the error above and client\BUILD.md.
) else (
    echo.
    echo [OK] Command completed. Build outputs: client\build\releases.
)
if "%~1"=="" pause
exit /b %BUILD_EXIT%
