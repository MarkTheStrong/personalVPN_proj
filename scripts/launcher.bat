@echo off
cd /d "%~dp0.."

echo Starting TLS Server Launcher...
echo.
echo Note ***(please compile if you haven't already!)
echo.
echo WELCOME!
echo.
:menu
cls
echo =====================================
echo       TLS Server Launcher
echo =====================================
echo.
echo 1. Compile the project
echo 2. Start the Server
echo 3. Start the Client
echo 4. Run Integration Test
echo 5. Exit
echo.
set /p choice="Choose/Enter option 1-5 (number only): "

if "%choice%"=="1" goto compile
if "%choice%"=="2" goto startServer
if "%choice%"=="3" goto startClient
if "%choice%"=="4" goto runIntegrationTest
if "%choice%"=="5" goto exit

echo Invalid choice, please try again.
timeout /t 2 >nul
goto menu

:compile
echo.
echo Compiling the project!
call scripts\compile.bat
goto menu

:startServer
echo.
echo Booting up that server!
start cmd /k "cd /d "%~dp0.." && scripts\start_Server.bat"
goto menu

:startClient
echo.
echo Starting the client side!
start cmd /k "cd /d "%~dp0.." && scripts\start_Client.bat"
goto menu

:runIntegrationTest
echo.
echo Running that test!
call scripts\run_test.bat
goto menu

:exit
echo.
echo Exiting the launcher
echo Thanks for using my TLS Server Launcher!
echo Goodbye!
timeout /t 1 >nul
exit
