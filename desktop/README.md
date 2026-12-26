# StockFlow Desktop - Guía de Versión de Escritorio (.exe)

Esta carpeta contiene la **versión completa de escritorio** de la aplicación **StockFlow**, diseñada para ejecutarse de forma independiente en computadoras con **Windows** como un archivo ejecutable `.exe` (o directamente con Python).

---

## 🚀 Cómo obtener y ejecutar `StockFlow.exe`

### Opción 1: Generación automática en 1 Clic (Recomendada)
1. Descarga el proyecto desde AI Studio haciendo clic en los 3 puntos de la esquina superior derecha y seleccionando **"Export as ZIP"** (o descarga esta carpeta `desktop`).
2. En tu computadora con Windows, entra a la carpeta `desktop`.
3. Haz doble clic en el archivo:
   ```text
   compilar_a_exe.bat
   ```
4. El script preparará todo automáticamente y creará tu archivo:
   ```text
   desktop\dist\StockFlow.exe
   ```
5. **¡Listo!** Ya tienes tu archivo ejecutable independiente `.exe`. Puedes copiarlo a tu Escritorio, llevarlo en una memoria USB o abrirlo con doble clic.

---

### Opción 2: Compilación manual mediante la consola de Windows (CMD o PowerShell)
Abre la consola en la carpeta `desktop` y escribe:
```bash
pip install pyinstaller
pyinstaller --onefile --noconsole --name "StockFlow" desktop_app.py
```
El archivo `.exe` se generará en la carpeta `dist\StockFlow.exe`.

---

### Opción 3: Ejecución directa sin compilar
Si tienes Python instalado y quieres abrir la aplicación de inmediato sin esperar a compilar:
- Haz doble clic en `iniciar_escritorio.bat` o escribe en tu terminal:
  ```bash
  python desktop_app.py
  ```
La aplicación abrirá automáticamente la ventana de interfaz gráfica en tu pantalla.

---

## 📱 ¿Quieres ejecutar la app móvil Android directamente en Windows?
Si prefieres usar la versión idéntica a la del teléfono móvil en tu PC:
1. Puedes descargar el APK de la aplicación desde el menú de AI Studio.
2. En Windows 10/11, puedes abrir el `.apk` directamente usando:
   - **WSA** (Windows Subsystem for Android).
   - **BlueStacks 5**, **LDPlayer** o **Google Play Games para PC**.

---

## ✨ Características incluidas en la versión de Escritorio
- **Inventario:** Control detallado de SKU, nombre, colores, tallas, precios de compra y venta, stock disponible y conteo de mermas/unidades defectuosas independientes.
- **Gestión de Pedidos:** Registro completo de salidas con DNI, teléfono, dirección de despacho, método de pago y estados.
- **Motor de Predicción Logística:** Resolución de las ecuaciones diferenciales $dI/dt = -(a + b\cdot t) - \mu I(t)$ mediante Runge-Kutta 4, cálculo analítico de $t_{crit}$, cálculo de holgura $H = t_{crit} - L$ y disparo automático de alertas críticas **ORDENAR YA** cuando $H < 0$.
- **Dashboard de Rotación:** Cálculo del volumen total mediante cálculo integral definido en periodos seleccionables (7, 15, 30, 60 y 90 días) con ranking visual ordenado de mayor a menor rotación.
- **Exportación:** Exportación en 1 clic a Excel (`.csv`) y vista de impresión / PDF.
