@echo off
cd /d "%~dp0.."
py -3 client\package_downloads.py
if errorlevel 1 exit /b 1
echo ZIP va JAR/JAD da san sang trong public\downloads.
