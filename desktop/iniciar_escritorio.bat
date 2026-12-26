@echo off
title StockFlow Desktop
color 0A
echo ===================================================================
echo                     INICIANDO STOCKFLOW DESKTOP
echo ===================================================================
echo Iniciando servidor local y abriendo interfaz de escritorio...
python desktop_app.py
if %errorlevel% neq 0 (
    echo.
    echo [ERROR] No se pudo ejecutar python desktop_app.py
    echo Asegurate de tener Python instalado y accesible en tu consola.
    pause
)
