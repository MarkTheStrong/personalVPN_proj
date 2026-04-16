@echo off
echo =====================================
echo       Running Integration Test
echo =====================================
cd /d "%~dp0.."

echo Starting VPN server in the background (Its needed for the test to run)
start "VPN Server" cmd /c "cd /d "%~dp0.." && java -cp out server.tlsServer 8443"

echo Booting up that server! Waiting for it to fully start...
timeout /t 3 /nobreak >nul

echo.
echo Running the test! 
java -cp out tests.fullTunnelIntegrationTest

echo.
echo =====================================
echo Test Done! WOW that was painless... hopefully
echo =====================================
echo.
echo Note***** : The vpn is going to be still running in the background. 
echo To stop it, use Ctrl + C in the server window to stop it.
echo Or close the server window.
echo.
echo Press any key to exit...
pause >nul
