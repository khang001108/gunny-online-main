@echo off
cd /d "%~dp0"
if "%~1"=="" (
 echo Keo file Gunny_UI_Layout.json vao file BAT nay.
 echo Hoac chay: python apply_lobby.py "duong-dan-JSON"
 pause
 exit /b 1
)
python "%~dp0apply_lobby.py" "%~1"
if errorlevel 1 (
 echo Apply failed. Review error above.
 pause
 exit /b 1
)
echo Updated lobby assets and Java coordinates. Build JAR again.
pause
