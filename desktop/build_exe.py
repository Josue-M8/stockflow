"""
Constructor del ejecutable StockFlow.exe
Ejecuta PyInstaller para crear un ejecutable portable .exe de un solo archivo.
"""

import os
import sys
import subprocess

def build():
    current_dir = os.path.dirname(os.path.abspath(__file__))
    target_script = os.path.join(current_dir, "desktop_app.py")
    
    print("=" * 60)
    print(" Compilando StockFlow.exe con PyInstaller")
    print(f" Script objetivo: {target_script}")
    print("=" * 60)

    # Asegurar PyInstaller
    try:
        import PyInstaller
    except ImportError:
        print("[*] PyInstaller no encontrado. Instalando mediante pip...")
        subprocess.check_call([sys.executable, "-m", "pip", "install", "pyinstaller"])

    cmd = [
        sys.executable, "-m", "PyInstaller",
        "--onefile",
        "--name", "StockFlow",
        "--clean",
        target_script
    ]
    
    print("[*] Ejecutando comando:", " ".join(cmd))
    ret = subprocess.call(cmd, cwd=current_dir)
    if ret == 0:
        exe_path = os.path.join(current_dir, "dist", "StockFlow.exe" if os.name == "nt" else "StockFlow")
        print("\n" + "=" * 60)
        print(" [OK] ¡Compilación exitosa!")
        print(f" Ubicación del ejecutable: {exe_path}")
        print("=" * 60)
    else:
        print(f"\n[!] Error en la compilación. Código de salida: {ret}")

if __name__ == "__main__":
    build()
