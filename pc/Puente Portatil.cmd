@echo off
rem Cambia 192.168.0.154 por la IP del equipo que hace de proxy:
rem   - PC: IP local del PC (por ejemplo 192.168.0.154)
rem   - movil con hotspot: IP que muestra la app Puente (suele ser 192.168.43.1)
set "HTTP_PROXY=http://192.168.0.154:8080"
set "HTTPS_PROXY=http://192.168.0.154:8080"
set "NO_PROXY=localhost,127.0.0.1"
opencode
