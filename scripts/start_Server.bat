@echo off
echo =====================================
echo      Starting VPN Server Side
echo =====================================
cd /d "%~dp0.."
java -cp out server.tlsServer 8443
echo.
echo Server stopped.
pause