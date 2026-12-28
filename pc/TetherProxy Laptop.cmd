@echo off
rem Replace 192.168.0.154 with the IP of the device running the proxy:
rem   - PC: local IP of the PC (for example 192.168.0.154)
rem   - Phone hotspot: the IP shown in the TetherProxy app (usually 192.168.43.1)
set "HTTP_PROXY=http://192.168.0.154:8080"
set "HTTPS_PROXY=http://192.168.0.154:8080"
set "NO_PROXY=localhost,127.0.0.1"
opencode
