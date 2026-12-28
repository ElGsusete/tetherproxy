@echo off
setlocal
title TetherProxy - HTTP/HTTPS proxy 192.168.0.154:8080 - DO NOT CLOSE THIS WINDOW
rem Change 192.168.0.154 to this PC's local IP if your network is different.
set "PY=%LOCALAPPDATA%\Programs\Python\Python313\python.exe"
if not exist "%PY%" set "PY=python"
"%PY%" "%~dp0proxy.py" --host 192.168.0.154 --port 8080
echo.
echo Proxy stopped. Press any key to close.
pause >nul
