@echo off
echo ======================================================================
echo Starting Vendor Management System (VMS) Frontend (React + Vite)
echo URL: http://localhost:5173
echo ======================================================================

set SCRIPT_DIR=%~dp0
if exist "%SCRIPT_DIR%VMS-PROJECT\VMS-FRONTEND" (
    cd /d "%SCRIPT_DIR%VMS-PROJECT\VMS-FRONTEND"
) else if exist "%SCRIPT_DIR%VMS-FRONTEND" (
    cd /d "%SCRIPT_DIR%VMS-FRONTEND"
) else if exist "%SCRIPT_DIR%frontend" (
    cd /d "%SCRIPT_DIR%frontend"
)

call npm run dev
pause
