@echo off
title Generador de Ejecutable StockFlow (.exe)
color 0E
echo ===================================================================
echo             GENERADOR DE EJECUTABLE WINDOWS (.EXE)
echo                       STOCKFLOW DESKTOP
echo ===================================================================
echo.
echo Paso 1: Verificando instalacion de Python...
python --version >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERROR] No se encontro Python en tu sistema.
    echo Por favor descarga e instala Python desde: https://www.python.org/downloads/
    echo Asegurate de marcar la casilla "Add Python to PATH" durante la instalacion.
    echo.
    pause
    exit /b
)
echo [OK] Python detectado correctamente.
echo.

echo Paso 2: Instalando/Actualizando PyInstaller...
pip install --upgrade pyinstaller
if %errorlevel% neq 0 (
    echo [ERROR] Ocurrio un fallo al instalar PyInstaller con pip.
    pause
    exit /b
)
echo [OK] PyInstaller listo.
echo.

echo Paso 3: Compilando StockFlow.exe (un solo archivo ejecutable)...
python -m PyInstaller --onefile --noconsole --name "StockFlow" desktop_app.py

if %errorlevel% neq 0 (
    echo [!] Reintentando compilacion con consola para diagnostico...
    python -m PyInstaller --onefile --name "StockFlow" desktop_app.py
)

echo.
echo ===================================================================
echo              COMPILACION COMPLETADA EXITOSAMENTE!
echo ===================================================================
echo Tu archivo ejecutable (.exe) ha sido generado en la carpeta:
echo.
echo       dist\StockFlow.exe
echo.
echo Puedes mover ese archivo "StockFlow.exe" a tu Escritorio o a
echo cualquier otra computadora con Windows y funcionara directamente.
echo ===================================================================
echo.
pause
