@echo off
cd /d "%~dp0.."
py -3 client\retire_asha.py
if errorlevel 1 exit /b 1
