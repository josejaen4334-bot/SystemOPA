@echo off
REM Inicia SystemOPA pidiendo la clave de MySQL (no queda guardada en ningun archivo).
set /p DB_PASSWORD=Clave de MySQL: 
call gradlew.bat bootRun
