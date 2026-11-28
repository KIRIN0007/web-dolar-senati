@echo off
setlocal
where python.exe >nul 2>&1
if not errorlevel 1 (
    python.exe -B "%~dp0iniciar.py" %*
    if errorlevel 1 pause
    exit /b
)

where py.exe >nul 2>&1
if not errorlevel 1 (
    py.exe -3 -B "%~dp0iniciar.py" %*
    if errorlevel 1 pause
    exit /b
)

echo No se encontro Python 3. Instalalo y vuelve a ejecutar este archivo.
pause
exit /b 1
