@echo off
echo ======================================================================
echo Starting Vendor Management System (VMS) Backend (Spring Boot 3.3.4)
echo Port: 8080 ^| Database: H2 Console at http://localhost:8080/h2-console
echo ======================================================================

set SCRIPT_DIR=%~dp0
if exist "%SCRIPT_DIR%VMS-PROJECT\VMS-BACKEND\VMS---" (
    cd /d "%SCRIPT_DIR%VMS-PROJECT\VMS-BACKEND\VMS---"
) else if exist "%SCRIPT_DIR%VMS-BACKEND\VMS---" (
    cd /d "%SCRIPT_DIR%VMS-BACKEND\VMS---"
) else if exist "%SCRIPT_DIR%backend" (
    cd /d "%SCRIPT_DIR%backend"
)

if exist "target\potla-vms-1.0.0.jar" (
    echo Found packaged jar: potla-vms-1.0.0.jar
    java -jar target\potla-vms-1.0.0.jar
) else if exist "target\vendor-management-system-1.0.0.jar" (
    echo Found packaged jar: vendor-management-system-1.0.0.jar
    java -jar target\vendor-management-system-1.0.0.jar
) else (
    echo Running with Maven...
    mvn spring-boot:run
)
pause
