@echo off
setlocal
echo ============================================
echo  Instalador - PinAE
echo ============================================
echo.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0install.ps1" %*
if errorlevel 1 (
    echo.
    echo Falha na instalacao do PinAE.
    pause
    exit /b 1
)
echo.
pause
