@echo off
setlocal
cd /d "%~dp0.."
set "PY=py -3"
where py >nul 2>nul
if errorlevel 1 set "PY=python"
if not "%~1"=="" goto args
:menu
cls
echo 1. E72 JAR
echo 2. E6 JAR
echo 3. N8 JAR (640x360)
echo 4. E72 SISX
echo 5. E6 SISX
echo 6. All JAR
echo 7. All supported JAR and SISX
echo 0. Exit
choice /c 12345670 /n /m "Select: "
set "OPT=%errorlevel%"
if "%OPT%"=="8" exit /b 0
if "%OPT%"=="1" %PY% client\build_one.py e72
if "%OPT%"=="2" %PY% client\build_one.py e6
if "%OPT%"=="3" %PY% client\build_one.py 640x360
if "%OPT%"=="4" %PY% client\build_all.py --target sisx --device e72
if "%OPT%"=="5" %PY% client\build_all.py --target sisx --device e6
if "%OPT%"=="6" %PY% client\build_all.py --target jar
if "%OPT%"=="7" %PY% client\build_all.py
if errorlevel 1 (echo BUILD FAILED) else (echo BUILD COMMAND FINISHED)
pause
goto menu
:args
%PY% client\build_all.py %*
exit /b %errorlevel%
