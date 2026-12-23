@echo off
REM Modo produccion: sin cuentas demo y cookie solo por HTTPS (requiere HTTPS delante).
set /p DB_PASSWORD=Clave de MySQL: 
set SPRING_PROFILES_ACTIVE=prod
call gradlew.bat bootRun
