@echo off
setlocal
title Puente - Proxy HTTP/HTTPS 192.168.0.154:8080 - NO CERRAR ESTA VENTANA
rem Cambia 192.168.0.154 por la IP local de este PC si tu red es distinta.
set "PY=%LOCALAPPDATA%\Programs\Python\Python313\python.exe"
if not exist "%PY%" set "PY=python"
"%PY%" "%~dp0proxy.py" --host 192.168.0.154 --port 8080
echo.
echo Proxy detenido. Pulsa una tecla para cerrar.
pause >nul
