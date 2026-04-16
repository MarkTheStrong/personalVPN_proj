@echo off
echo Compiling TLS Server...
cd /d "%~dp0.."

if not exist out mkdir out

javac -d out client/*.java server/*.java common/*.java tests/*.java

if errorlevel 1 (
    echo.
    echo =====================================
    echo        Compilation failed!
    echo Please check the error messages above
    echo and fix any issues before trying again.
    echo =====================================
    echo.
) else (
    echo.
    echo =====================================
    echo   Compilation successful WOOHOOO
    echo =====================================
    echo.
    echo You can now run: 
    echo - .\scripts\start_Server.bat (starts the server)
    echo - .\scripts\start_Client.bat (starts the client)
    echo - .\scripts\run_Test.bat (runs the test)
    echo - .\scripts\launcher.bat (starts the interactive menu *** recommended ***)
    echo.
)

echo Press any key to exit...
pause >nul