@echo off
title Kaname Strike
if not exist "%~dp0start.ps1" goto zip
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0start.ps1"
if errorlevel 1 pause
exit /b
:zip
echo.
echo   Du hast die Datei direkt in der ZIP gestartet.
echo   Schliesse die ZIP, klicke sie mit rechts an und waehle "Alle extrahieren".
echo   Starte danach START-HIER.bat im neuen Ordner.
echo.
pause
