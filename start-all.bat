@echo off
echo ======================================================================
echo Starting Vendor Management System (VMS) - Full Stack Launcher
echo ======================================================================
start "VMS-Backend" cmd /c "%~dp0start-backend.bat"
timeout /t 5 /nobreak >nul
start "VMS-Frontend" cmd /c "%~dp0start-frontend.bat"
echo Both servers initiated!
echo Backend: http://localhost:8080
echo Frontend: http://localhost:5173
echo Press any key to close this launcher window...
pause >nul
