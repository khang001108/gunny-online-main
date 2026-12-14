@echo off
setlocal
python "%~dp0offline\pc_test_launcher.py" %*
if errorlevel 1 pause
