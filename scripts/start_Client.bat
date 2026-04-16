@echo off 
echo ======================================
echo       Starting TLS Client
echo ======================================
echo.
echo Instructions:
echo 1. When prompted for compression, enter "true" or "false" (without quotes) to enable or disable compression.
echo 2. When prompted for destination, enter "host:port" (without quotes e.g. "httpbin.org:80")
echo 3. Type HTTP requests directly to tunnel them
echo.
cd /d "%~dp0.."
java -cp out client.tlsClient localhost 8443
echo.
echo Client disconnected.
pause
