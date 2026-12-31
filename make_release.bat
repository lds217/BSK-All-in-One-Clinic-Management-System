@echo off
REM Double-click to build a release: asks for the version and what changed, then opens the files and the GitHub page.
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "tools\make_release.ps1" -Open
echo.
pause
