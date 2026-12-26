"""
StockFlow Desktop - Sistema Integral de Gestión de Inventario, Pedidos y Predicción Logística
Versión de escritorio adaptada con interfaz moderna y motor de ecuaciones diferenciales.

Puede ejecutarse directamente con Python o compilarse a un ejecutable independiente (.exe)
utilizando PyInstaller mediante el script 'compilar_a_exe.bat' incluido.
"""

import os
import sys
import json
import math
import webbrowser
import threading
from http.server import HTTPServer, BaseHTTPRequestHandler
from urllib.parse import parse_qs, urlparse
from typing import Dict, Any, List

# Cuando corre como .exe (PyInstaller), __file__ apunta a una carpeta temporal que se borra
# al cerrar; por eso los datos se guardan junto al ejecutable.
if getattr(sys, "frozen", False):
    APP_DIR = os.path.dirname(os.path.abspath(sys.executable))
else:
    APP_DIR = os.path.dirname(os.path.abspath(__file__))
DB_FILE = os.path.join(APP_DIR, "stockflow_db.json")

# ==============================================================================
# MOTOR MATEMÁTICO: ECUACIONES DIFERENCIALES Y CÁLCULO INTEGRAL
# ==============================================================================

def rk4_step(t: float, I: float, h: float, a: float, b: float, mu: float) -> float:
    """Paso de Runge-Kutta orden 4 para dI/dt = -(a + b*t) - mu*I."""
    def f(curr_t: float, curr_I: float) -> float:
        return -(a + b * curr_t) - mu * curr_I
    k1 = f(t, I)
    k2 = f(t + 0.5 * h, I + 0.5 * h * k1)
    k3 = f(t + 0.5 * h, I + 0.5 * h * k2)
    k4 = f(t + h, I + h * k3)
    return I + (h / 6.0) * (k1 + 2.0 * k2 + 2.0 * k3 + k4)

def evaluate_differential_model(I_0: float, S_safety: float, L: float, a: float, b: float = 0.0, mu: float = 0.0) -> Dict[str, Any]:
    """
    Evalúa dI/dt = -(a + b*t) - mu*I(t)
    Resuelve I(t_crit) = S_safety y calcula Holgura H = t_crit - L.
    """
    if a <= 0.0 and b <= 0.0:
        return {"t_crit": 999.0, "H": 999.0, "status": "Normal", "formula": "Sin demanda"}

    if mu <= 1e-9 and abs(b) <= 1e-9:
        # Caso sin mermas ni aceleración
        t_crit = (I_0 - S_safety) / a if a > 0 else 999.0
        formula = f"I(t) = {I_0:.2f} - {a:.2f}*t"
    elif mu > 1e-9 and abs(b) <= 1e-9:
        # Caso con factor integrante mu: I(t) = (I_0 + a/mu)*e^(-mu*t) - a/mu
        k = I_0 + (a / mu)
        shift = a / mu
        formula = f"I(t) = {k:.2f}*e^(-{mu:.3f}t) - {shift:.2f}"
        target = S_safety + shift
        if target > 0 and k > target:
            t_crit = -math.log(target / k) / mu
        else:
            t_crit = 0.0
    else:
        # Solución numérica mediante Runge-Kutta 4
        dt = 0.005
        curr_t = 0.0
        curr_I = I_0
        t_crit = 0.0
        while curr_t < 100.0:
            if curr_I <= S_safety:
                t_crit = curr_t
                break
            curr_I = rk4_step(curr_t, curr_I, dt, a, b, mu)
            curr_t += dt
        formula = "Solución Numérica RK4"

    H = t_crit - L
    status = "ORDENAR YA" if H < 0 else "Normal"
    return {
        "t_crit": round(t_crit, 2),
        "H": round(H, 2),
        "status": status,
        "formula": formula
    }

def calculate_sales_integral(a: float, A: float = 0.0, T: float = 30.0, horizon_T: float = 30.0) -> float:
    """Calcula Ventas(T) = integral_0^T V(t) dt."""
    if horizon_T <= 0:
        return 0.0
    omega = 2.0 * math.pi / T if T > 0 else 0.0
    if omega > 1e-9:
        sine_term = math.sin(2.0 * omega * horizon_T) / (4.0 * omega)
        integral_val = a * horizon_T + A * (horizon_T / 2.0 - sine_term)
    else:
        integral_val = (a + A / 2.0) * horizon_T
    return round(max(0.0, integral_val), 2)

# ==============================================================================
# BASE DE DATOS LOCAL
# ==============================================================================

def get_initial_db() -> Dict[str, Any]:
    return {
        "products": [
            {
                "id": 1,
                "sku": "LEN-2387T",
                "name": "Lentes Modelo 2387T",
                "color": "Negro Mate",
                "size": "Estándar",
                "purchase_cost": 4.50,
                "selling_price": 14.99,
                "stock_available": 40,
                "stock_defective": 0,
                "safety_stock": 10.0,
                "lead_time_days": 5.0,
                "daily_regular_sales": 1.2,
                "peak_sales": 0.0,
                "peak_cycle_days": 7.0,
                "merma_rate": 0.0
            },
            {
                "id": 2,
                "sku": "LEN-81760",
                "name": "Lentes Modelo 81760",
                "color": "Carey Ámbar",
                "size": "Mediano",
                "purchase_cost": 5.20,
                "selling_price": 16.50,
                "stock_available": 35,
                "stock_defective": 1,
                "safety_stock": 5.0,
                "lead_time_days": 10.0,
                "daily_regular_sales": 2.0,
                "peak_sales": 0.0,
                "peak_cycle_days": 7.0,
                "merma_rate": 0.01
            },
            {
                "id": 3,
                "sku": "LEN-1208",
                "name": "Lentes Modelo 1208",
                "color": "Dorado Metálico",
                "size": "Grande",
                "purchase_cost": 6.00,
                "selling_price": 18.00,
                "stock_available": 30,
                "stock_defective": 0,
                "safety_stock": 5.0,
                "lead_time_days": 15.0,
                "daily_regular_sales": 2.5,
                "peak_sales": 0.0,
                "peak_cycle_days": 7.0,
                "merma_rate": 0.0
            }
        ],
        "orders": [
            {
                "id": 1,
                "customer_name": "María Quispe",
                "dni": "72849102",
                "phone": "+51 984 123 456",
                "shipping_address": "Av. Larco 450, Miraflores, Lima",
                "payment_method": "Yape / Plin",
                "status": "Enviado",
                "product_sku": "LEN-2387T",
                "quantity": 2,
                "total": 29.98,
                "date": "2026-11-03"
            },
            {
                "id": 2,
                "customer_name": "Carlos Mendoza",
                "dni": "45918234",
                "phone": "+51 912 345 678",
                "shipping_address": "Jr. Puno 320, Arequipa",
                "payment_method": "Transferencia BCP",
                "status": "Pendiente",
                "product_sku": "LEN-1208",
                "quantity": 1,
                "total": 18.00,
                "date": "2026-11-04"
            }
        ]
    }

def load_db() -> Dict[str, Any]:
    if not os.path.exists(DB_FILE):
        db = get_initial_db()
        save_db(db)
        return db
    try:
        with open(DB_FILE, "r", encoding="utf-8") as f:
            return json.load(f)
    except Exception:
        db = get_initial_db()
        save_db(db)
        return db

def save_db(data: Dict[str, Any]) -> None:
    with open(DB_FILE, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)

# ==============================================================================
# INTERFAZ GRÁFICA WEB MODERNA (EMBEDDED)
# ==============================================================================

HTML_TEMPLATE = """<!DOCTYPE html>
<html lang="es">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>StockFlow Desktop - Gestión y Predicción Logística</title>
<style>
:root {
  --yolk-yellow: #F9B828;
  --warm-orange: #FF7043;
  --fresh-mint: #26A69A;
  --bg-color: #FAF8F2;
  --surface-color: #FFFFFF;
  --text-main: #1B1B1E;
  --text-muted: #59585E;
  --border-color: #E5DFC9;
  --danger-color: #E53935;
}

* { box-sizing: border-box; margin: 0; padding: 0; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; }

body { background: var(--bg-color); color: var(--text-main); min-height: 100vh; display: flex; flex-direction: column; }

header {
  background: #141416;
  color: white;
  padding: 14px 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 2px 8px rgba(0,0,0,0.15);
}

.brand { display: flex; align-items: center; gap: 12px; }
.logo-icon { width: 36px; height: 36px; border-radius: 10px; background: var(--yolk-yellow); display: flex; align-items: center; justify-content: center; font-weight: bold; font-size: 20px; color: #141416; }
.brand-title { font-size: 18px; font-weight: 700; letter-spacing: -0.5px; }
.brand-subtitle { font-size: 11px; color: #A6A5AD; }

nav {
  display: flex;
  background: var(--surface-color);
  border-bottom: 1px solid var(--border-color);
  padding: 0 24px;
  gap: 8px;
}

.nav-tab {
  padding: 14px 18px;
  border: none;
  background: none;
  font-size: 14px;
  font-weight: 600;
  color: var(--text-muted);
  cursor: pointer;
  border-bottom: 3px solid transparent;
  transition: all 0.2s;
}

.nav-tab:hover { color: var(--text-main); }
.nav-tab.active { color: var(--yolk-yellow); border-bottom-color: var(--yolk-yellow); }

main { flex: 1; padding: 24px; max-width: 1280px; margin: 0 auto; width: 100%; }

.view-section { display: none; }
.view-section.active { display: block; animation: fadeIn 0.25s ease-in; }

@keyframes fadeIn { from { opacity: 0; transform: translateY(6px); } to { opacity: 1; transform: translateY(0); } }

.card {
  background: var(--surface-color);
  border-radius: 14px;
  border: 1px solid var(--border-color);
  padding: 20px;
  margin-bottom: 20px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.04);
}

.card-title { font-size: 16px; font-weight: 700; margin-bottom: 14px; display: flex; justify-content: space-between; align-items: center; }

.grid-3 { display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 16px; margin-bottom: 20px; }

.metric-card {
  background: var(--surface-color);
  border-radius: 12px;
  padding: 16px;
  border-left: 5px solid var(--fresh-mint);
  border-top: 1px solid var(--border-color);
  border-right: 1px solid var(--border-color);
  border-bottom: 1px solid var(--border-color);
}

.metric-label { font-size: 12px; color: var(--text-muted); text-transform: uppercase; font-weight: 600; }
.metric-value { font-size: 24px; font-weight: 700; margin-top: 4px; }

table { width: 100%; border-collapse: collapse; margin-top: 10px; font-size: 13px; }
th, td { padding: 12px 14px; text-align: left; border-bottom: 1px solid var(--border-color); }
th { background: #F4F0E6; font-weight: 600; color: var(--text-muted); }
tr:hover { background: #FFF3CD; }

.badge { display: inline-block; padding: 4px 10px; border-radius: 20px; font-size: 11px; font-weight: 700; }
.badge-mint { background: rgba(38, 166, 154, 0.15); color: var(--fresh-mint); }
.badge-orange { background: rgba(255, 112, 67, 0.15); color: var(--warm-orange); }
.badge-yellow { background: rgba(249, 184, 40, 0.2); color: #C78500; }
.badge-danger { background: rgba(229, 57, 53, 0.15); color: var(--danger-color); }

.btn {
  padding: 8px 16px;
  border-radius: 8px;
  border: none;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  transition: opacity 0.2s;
}
.btn:hover { opacity: 0.9; }
.btn-primary { background: var(--yolk-yellow); color: #000; }
.btn-mint { background: var(--fresh-mint); color: #FFF; }
.btn-danger { background: var(--danger-color); color: #FFF; }
.btn-secondary { background: #E5DFC9; color: #1B1B1E; }

.form-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 14px; }
.form-group { display: flex; flex-direction: column; gap: 4px; }
.form-group label { font-size: 12px; font-weight: 600; color: var(--text-muted); }
.form-group input, .form-group select {
  padding: 9px 12px;
  border-radius: 8px;
  border: 1px solid var(--border-color);
  font-size: 13px;
  outline: none;
}
.form-group input:focus { border-color: var(--yolk-yellow); }

.bar-row { display: flex; align-items: center; gap: 12px; margin-bottom: 12px; font-size: 13px; }
.bar-label { width: 180px; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.bar-track { flex: 1; height: 26px; background: #F4F0E6; border-radius: 6px; overflow: hidden; position: relative; }
.bar-fill { height: 100%; border-radius: 6px; transition: width 0.5s ease; }
.bar-value { width: 80px; text-align: right; font-weight: 700; }

.modal { display: none; position: fixed; top: 0; left: 0; width: 100%; height: 100%; background: rgba(0,0,0,0.5); z-index: 100; align-items: center; justify-content: center; }
.modal.open { display: flex; }
.modal-content { background: white; border-radius: 14px; padding: 24px; max-width: 650px; width: 90%; max-height: 90vh; overflow-y: auto; }
</style>
</head>
<body>

<header>
  <div class="brand">
    <div class="logo-icon">S</div>
    <div>
      <div class="brand-title">StockFlow Desktop</div>
      <div class="brand-subtitle">Gestión de Importaciones, Pedidos y Predicción Logística</div>
    </div>
  </div>
  <div>
    <button class="btn btn-secondary" onclick="exportData('csv')">Exportar Excel (CSV)</button>
    <button class="btn btn-primary" onclick="exportData('html')">Imprimir / Reporte PDF</button>
  </div>
</header>

<nav>
  <button class="nav-tab active" onclick="switchTab('tab-prediccion')">Predicción Logística</button>
  <button class="nav-tab" onclick="switchTab('tab-rotacion')">Rotación de Inventario</button>
  <button class="nav-tab" onclick="switchTab('tab-inventario')">Productos & Inventario</button>
  <button class="nav-tab" onclick="switchTab('tab-pedidos')">Pedidos & Clientes</button>
</nav>

<main>
  <!-- TAB: PREDICCIÓN LOGÍSTICA -->
  <section id="tab-prediccion" class="view-section active">
    <div class="card" style="background: linear-gradient(135deg, #FFF3CD 0%, #FFFFFF 100%);">
      <div class="card-title">
        <span>Control de Stock y Motor Predictivo de Alertas</span>
        <span class="badge badge-yellow">Ecuaciones Diferenciales Runge-Kutta 4</span>
      </div>
      <p style="font-size: 13px; color: var(--text-muted); margin-bottom: 16px;">
        Evaluación de la condición crítica de agotamiento $I(t_{crit}) = S_{safety}$ y cálculo de la Holgura Operativa $H = t_{crit} - L$. Si la holgura es inferior a cero, se dispara la alerta crítica <b>ORDENAR YA</b>.
      </p>
      
      <div id="prediction-cards" class="grid-3"></div>
    </div>

    <div class="card">
      <div class="card-title">Detalle de Parámetros y Estados de Pedido</div>
      <table id="table-prediction">
        <thead>
          <tr>
            <th>Producto</th>
            <th>Stock Inicial (I₀)</th>
            <th>Reserva Emergencia</th>
            <th>Tiempo Importación (L)</th>
            <th>Venta Regular (u/d)</th>
            <th>Tasa Merma (μ)</th>
            <th>Días Críticos (t_crit)</th>
            <th>Holgura (H)</th>
            <th>Estado</th>
          </tr>
        </thead>
        <tbody></tbody>
      </table>
    </div>
  </section>

  <!-- TAB: ROTACIÓN DE INVENTARIO -->
  <section id="tab-rotacion" class="view-section">
    <div class="card">
      <div class="card-title">
        <span>Ranking de Rotación de Modelos</span>
        <div>
          <label style="font-size: 12px; font-weight: 600; margin-right: 6px;">Horizonte de tiempo (T):</label>
          <select id="period-select" onchange="renderTurnover()" style="padding: 6px 12px; border-radius: 8px;">
            <option value="7">7 días</option>
            <option value="15">15 días</option>
            <option value="30" selected>30 días (Mes)</option>
            <option value="60">60 días</option>
            <option value="90">90 días</option>
          </select>
        </div>
      </div>
      <p style="font-size: 13px; color: var(--text-muted); margin-bottom: 16px;">
        Proyección de ventas acumuladas ordenada de mayor a menor rotación.
      </p>

      <div id="turnover-bars"></div>
    </div>
  </section>

  <!-- TAB: PRODUCTOS & INVENTARIO -->
  <section id="tab-inventario" class="view-section">
    <div class="card">
      <div class="card-title">
        <span>Catálogo de Productos Importados</span>
        <button class="btn btn-primary" onclick="openProductModal()">+ Registrar Nuevo Producto</button>
      </div>
      <table id="table-products">
        <thead>
          <tr>
            <th>Código / SKU</th>
            <th>Nombre del Producto</th>
            <th>Color / Talla</th>
            <th>Precio Compra / Venta</th>
            <th>Stock Disponible</th>
            <th>Mermas (Defectuosos)</th>
            <th>Acciones</th>
          </tr>
        </thead>
        <tbody></tbody>
      </table>
    </div>
  </section>

  <!-- TAB: PEDIDOS & CLIENTES -->
  <section id="tab-pedidos" class="view-section">
    <div class="card">
      <div class="card-title">
        <span>Gestión de Pedidos, Salidas y Clientes</span>
        <button class="btn btn-mint" onclick="openOrderModal()">+ Registrar Nueva Salida / Pedido</button>
      </div>
      <table id="table-orders">
        <thead>
          <tr>
            <th>Fecha</th>
            <th>Cliente</th>
            <th>DNI / Teléfono</th>
            <th>Dirección de Envío</th>
            <th>Producto</th>
            <th>Total</th>
            <th>Pago</th>
            <th>Estado</th>
            <th>Acciones</th>
          </tr>
        </thead>
        <tbody></tbody>
      </table>
    </div>
  </section>
</main>

<!-- MODAL PRODUCTO -->
<div id="modal-product" class="modal">
  <div class="modal-content">
    <h3 style="margin-bottom: 16px;">Registrar Producto</h3>
    <form id="form-product" onsubmit="saveProduct(event)">
      <div class="form-grid">
        <div class="form-group"><label>Código / SKU</label><input id="p-sku" required placeholder="LEN-999"></div>
        <div class="form-group"><label>Nombre del Producto</label><input id="p-name" required placeholder="Lentes Modelo X"></div>
        <div class="form-group"><label>Color</label><input id="p-color" required placeholder="Negro"></div>
        <div class="form-group"><label>Talla / Dimensiones</label><input id="p-size" required placeholder="Estándar"></div>
        <div class="form-group"><label>Costo de Compra ($ / S/)</label><input type="number" step="0.01" id="p-cost" required value="5.0"></div>
        <div class="form-group"><label>Precio de Venta</label><input type="number" step="0.01" id="p-price" required value="15.0"></div>
        <div class="form-group"><label>Stock Disponible</label><input type="number" id="p-stock" required value="30"></div>
        <div class="form-group"><label>Mermas / Defectuosos</label><input type="number" id="p-defective" required value="0"></div>
        <div class="form-group"><label>Reserva de Emergencia</label><input type="number" id="p-safety" required value="5"></div>
        <div class="form-group"><label>Tiempo de Importación (Días)</label><input type="number" id="p-lead" required value="10"></div>
        <div class="form-group"><label>Venta Diaria Regular (u/d)</label><input type="number" step="0.1" id="p-daily" required value="2.0"></div>
        <div class="form-group"><label>Tasa Merma Diaria (μ)</label><input type="number" step="0.001" id="p-mu" required value="0.0"></div>
      </div>
      <div style="margin-top: 20px; display: flex; justify-content: flex-end; gap: 10px;">
        <button type="button" class="btn btn-secondary" onclick="closeModals()">Cancelar</button>
        <button type="submit" class="btn btn-primary">Guardar Producto</button>
      </div>
    </form>
  </div>
</div>

<!-- MODAL PEDIDO -->
<div id="modal-order" class="modal">
  <div class="modal-content">
    <h3 style="margin-bottom: 16px;">Registrar Salida / Pedido de Cliente</h3>
    <form id="form-order" onsubmit="saveOrder(event)">
      <div class="form-grid">
        <div class="form-group"><label>Nombre del Cliente</label><input id="o-name" required placeholder="Juan Pérez"></div>
        <div class="form-group"><label>DNI / Documento</label><input id="o-dni" required placeholder="72849102"></div>
        <div class="form-group"><label>Número de Teléfono</label><input id="o-phone" required placeholder="+51 999 888 777"></div>
        <div class="form-group"><label>Dirección de Envío</label><input id="o-address" required placeholder="Av. Principal 123"></div>
        <div class="form-group"><label>Producto</label><select id="o-product" required></select></div>
        <div class="form-group"><label>Cantidad</label><input type="number" id="o-qty" required value="1" min="1"></div>
        <div class="form-group"><label>Método de Pago</label>
          <select id="o-payment">
            <option>Yape / Plin</option>
            <option>Transferencia Bancaria</option>
            <option>Efectivo contra entrega</option>
            <option>Tarjeta de Crédito</option>
          </select>
        </div>
        <div class="form-group"><label>Estado del Pedido</label>
          <select id="o-status">
            <option>Pendiente</option>
            <option>Confirmado</option>
            <option>Enviado</option>
            <option>Entregado</option>
          </select>
        </div>
      </div>
      <div style="margin-top: 20px; display: flex; justify-content: flex-end; gap: 10px;">
        <button type="button" class="btn btn-secondary" onclick="closeModals()">Cancelar</button>
        <button type="submit" class="btn btn-mint">Registrar Salida</button>
      </div>
    </form>
  </div>
</div>

<script>
let state = { products: [], orders: [] };

async function loadData() {
  const res = await fetch('/api/data');
  state = await res.json();
  renderAll();
}

function renderAll() {
  renderPredictions();
  renderTurnover();
  renderProducts();
  renderOrders();
}

function switchTab(tabId) {
  document.querySelectorAll('.nav-tab').forEach(b => b.classList.remove('active'));
  document.querySelectorAll('.view-section').forEach(s => s.classList.remove('active'));
  event.target.classList.add('active');
  document.getElementById(tabId).classList.add('active');
}

function renderPredictions() {
  const container = document.getElementById('prediction-cards');
  const tbody = document.querySelector('#table-prediction tbody');
  container.innerHTML = '';
  tbody.innerHTML = '';

  state.products.forEach(p => {
    const isCritical = p.eval.status === 'ORDENAR YA';
    const cardColor = isCritical ? 'border-left: 5px solid var(--danger-color); background: #FFEBE5;' : 'border-left: 5px solid var(--fresh-mint);';
    
    container.innerHTML += `
      <div class="metric-card" style="${cardColor}">
        <div style="display: flex; justify-content: space-between; align-items: flex-start;">
          <div>
            <div class="metric-label">${p.sku}</div>
            <div style="font-weight: 700; font-size: 15px; margin-top: 2px;">${p.name}</div>
          </div>
          <span class="badge ${isCritical ? 'badge-danger' : 'badge-mint'}">${p.eval.status}</span>
        </div>
        <div style="margin-top: 14px; display: flex; justify-content: space-between;">
          <div>
            <div style="font-size: 11px; color: var(--text-muted);">DÍAS CRÍTICOS (t_crit)</div>
            <div style="font-size: 20px; font-weight: 700;">${p.eval.t_crit.toFixed(2)} d</div>
          </div>
          <div style="text-align: right;">
            <div style="font-size: 11px; color: var(--text-muted);">HOLGURA OPERATIVA (H)</div>
            <div style="font-size: 20px; font-weight: 700; color: ${isCritical ? 'var(--danger-color)' : 'var(--fresh-mint)'}">
              ${p.eval.H >= 0 ? '+' : ''}${p.eval.H.toFixed(2)} d
            </div>
          </div>
        </div>
      </div>
    `;

    tbody.innerHTML += `
      <tr>
        <td><b>${p.name}</b><br><small style="color:var(--text-muted);">${p.sku}</small></td>
        <td>${p.stock_available} u</td>
        <td>${p.safety_stock} u</td>
        <td>${p.lead_time_days} d</td>
        <td>${p.daily_regular_sales} u/d</td>
        <td>${p.merma_rate}</td>
        <td><b>${p.eval.t_crit.toFixed(2)} d</b></td>
        <td style="color:${isCritical ? 'var(--danger-color)' : 'inherit'}; font-weight: 700;">
          ${p.eval.H >= 0 ? '+' : ''}${p.eval.H.toFixed(2)} d
        </td>
        <td><span class="badge ${isCritical ? 'badge-danger' : 'badge-mint'}">${p.eval.status}</span></td>
      </tr>
    `;
  });
}

function renderTurnover() {
  const period = parseFloat(document.getElementById('period-select').value);
  const container = document.getElementById('turnover-bars');
  container.innerHTML = '';

  const ranked = state.products.map(p => {
    const val = (p.daily_regular_sales * period);
    return { ...p, turnoverVal: val };
  }).sort((a, b) => b.turnoverVal - a.turnoverVal);

  const maxVal = Math.max(...ranked.map(r => r.turnoverVal), 1);

  ranked.forEach((item, idx) => {
    const pct = Math.min(100, (item.turnoverVal / maxVal) * 100);
    const color = idx === 0 ? 'var(--fresh-mint)' : (idx === ranked.length - 1 ? 'var(--warm-orange)' : 'var(--yolk-yellow)');
    const tag = idx === 0 ? 'Top (Alta rotación)' : (idx === ranked.length - 1 ? 'Baja rotación' : 'Rotación media');

    container.innerHTML += `
      <div class="bar-row">
        <div class="bar-label" title="${item.name}">${idx + 1}. ${item.name}</div>
        <div class="bar-track">
          <div class="bar-fill" style="width: ${pct}%; background: ${color};"></div>
        </div>
        <div class="bar-value">${item.turnoverVal.toFixed(1)} u</div>
        <span class="badge ${idx === 0 ? 'badge-mint' : (idx === ranked.length - 1 ? 'badge-orange' : 'badge-yellow')}">${tag}</span>
      </div>
    `;
  });
}

function renderProducts() {
  const tbody = document.querySelector('#table-products tbody');
  const oSelect = document.getElementById('o-product');
  tbody.innerHTML = '';
  oSelect.innerHTML = '';

  state.products.forEach(p => {
    oSelect.innerHTML += `<option value="${p.sku}">${p.name} (${p.sku}) - S/ ${p.selling_price.toFixed(2)}</option>`;
    tbody.innerHTML += `
      <tr>
        <td><code>${p.sku}</code></td>
        <td><b>${p.name}</b></td>
        <td>${p.color} / ${p.size}</td>
        <td>Costo: $${p.purchase_cost.toFixed(2)} | Venta: S/ ${p.selling_price.toFixed(2)}</td>
        <td><b style="color:var(--fresh-mint);">${p.stock_available}</b> disponibles</td>
        <td><span style="color:var(--warm-orange);">${p.stock_defective}</span> mermas</td>
        <td>
          <button class="btn btn-secondary" style="padding:4px 8px;" onclick="deleteProduct('${p.sku}')">Eliminar</button>
        </td>
      </tr>
    `;
  });
}

function renderOrders() {
  const tbody = document.querySelector('#table-orders tbody');
  tbody.innerHTML = '';

  state.orders.forEach(o => {
    tbody.innerHTML += `
      <tr>
        <td>${o.date}</td>
        <td><b>${o.customer_name}</b></td>
        <td>DNI: ${o.dni}<br><small>${o.phone}</small></td>
        <td>${o.shipping_address}</td>
        <td><code>${o.product_sku}</code> (x${o.quantity})</td>
        <td><b>S/ ${o.total.toFixed(2)}</b></td>
        <td><span class="badge badge-yellow">${o.payment_method}</span></td>
        <td><span class="badge badge-mint">${o.status}</span></td>
        <td>
          <button class="btn btn-secondary" style="padding:4px 8px;" onclick="deleteOrder(${o.id})">Borrar</button>
        </td>
      </tr>
    `;
  });
}

function openProductModal() { document.getElementById('modal-product').classList.add('open'); }
function openOrderModal() { document.getElementById('modal-order').classList.add('open'); }
function closeModals() { document.querySelectorAll('.modal').forEach(m => m.classList.remove('open')); }

async function saveProduct(e) {
  e.preventDefault();
  const prod = {
    sku: document.getElementById('p-sku').value,
    name: document.getElementById('p-name').value,
    color: document.getElementById('p-color').value,
    size: document.getElementById('p-size').value,
    purchase_cost: parseFloat(document.getElementById('p-cost').value),
    selling_price: parseFloat(document.getElementById('p-price').value),
    stock_available: parseInt(document.getElementById('p-stock').value),
    stock_defective: parseInt(document.getElementById('p-defective').value),
    safety_stock: parseFloat(document.getElementById('p-safety').value),
    lead_time_days: parseFloat(document.getElementById('p-lead').value),
    daily_regular_sales: parseFloat(document.getElementById('p-daily').value),
    merma_rate: parseFloat(document.getElementById('p-mu').value)
  };
  await fetch('/api/products', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(prod) });
  closeModals();
  loadData();
}

async function saveOrder(e) {
  e.preventDefault();
  const sku = document.getElementById('o-product').value;
  const p = state.products.find(x => x.sku === sku);
  const qty = parseInt(document.getElementById('o-qty').value);
  const ord = {
    customer_name: document.getElementById('o-name').value,
    dni: document.getElementById('o-dni').value,
    phone: document.getElementById('o-phone').value,
    shipping_address: document.getElementById('o-address').value,
    product_sku: sku,
    quantity: qty,
    payment_method: document.getElementById('o-payment').value,
    status: document.getElementById('o-status').value,
    total: p ? p.selling_price * qty : 0,
    date: new Date().toISOString().split('T')[0]
  };
  await fetch('/api/orders', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(ord) });
  closeModals();
  loadData();
}

async function deleteProduct(sku) {
  if (!confirm('¿Eliminar producto ' + sku + '?')) return;
  await fetch('/api/products/' + sku, { method: 'DELETE' });
  loadData();
}

async function deleteOrder(id) {
  if (!confirm('¿Eliminar este pedido?')) return;
  await fetch('/api/orders/' + id, { method: 'DELETE' });
  loadData();
}

function exportData(type) {
  window.open('/export/' + type, '_blank');
}

loadData();
</script>
</body>
</html>
"""

# ==============================================================================
# SERVIDOR HTTP REST & DESKTOP RUNNER
# ==============================================================================

class DesktopRequestHandler(BaseHTTPRequestHandler):
    def log_message(self, format, *args):
        # Sin consola (--noconsole) sys.stderr es None y el log por defecto haría fallar cada petición.
        pass

    def do_GET(self):
        url = urlparse(self.path)
        if url.path == "/" or url.path == "/index.html":
            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.end_headers()
            self.wfile.write(HTML_TEMPLATE.encode("utf-8"))
            return

        db = load_db()

        if url.path == "/api/data":
            # Calcular evaluaciones analíticas para cada producto
            enhanced_prods = []
            for p in db.get("products", []):
                ev = evaluate_differential_model(
                    I_0=float(p.get("stock_available", 0)),
                    S_safety=float(p.get("safety_stock", 0)),
                    L=float(p.get("lead_time_days", 0)),
                    a=float(p.get("daily_regular_sales", 0)),
                    b=0.0,
                    mu=float(p.get("merma_rate", 0.0))
                )
                enhanced_prods.append({**p, "eval": ev})

            self.send_response(200)
            self.send_header("Content-Type", "application/json")
            self.end_headers()
            self.wfile.write(json.dumps({"products": enhanced_prods, "orders": db.get("orders", [])}).encode("utf-8"))
            return

        if url.path == "/export/csv":
            self.send_response(200)
            self.send_header("Content-Type", "text/csv; charset=utf-8")
            self.send_header("Content-Disposition", "attachment; filename=StockFlow_Inventario.csv")
            self.end_headers()
            import csv, io
            buf = io.StringIO()
            w = csv.writer(buf)
            w.writerow(["SKU", "Nombre", "Stock Disponible", "Mermas", "Venta Regular", "Reserva", "Lead Time", "t_crit", "Holgura", "Estado"])
            for p in db.get("products", []):
                ev = evaluate_differential_model(
                    I_0=float(p.get("stock_available", 0)),
                    S_safety=float(p.get("safety_stock", 0)),
                    L=float(p.get("lead_time_days", 0)),
                    a=float(p.get("daily_regular_sales", 0)),
                    mu=float(p.get("merma_rate", 0.0))
                )
                w.writerow([p.get('sku'), p.get('name'), p.get('stock_available'), p.get('stock_defective'), p.get('daily_regular_sales'), p.get('safety_stock'), p.get('lead_time_days'), ev['t_crit'], ev['H'], ev['status']])
            # utf-8-sig para que Excel muestre bien las tildes
            self.wfile.write(buf.getvalue().encode("utf-8-sig"))
            return

        if url.path == "/export/html":
            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.end_headers()
            report = """<!DOCTYPE html><html><head><meta charset='utf-8'><title>Reporte StockFlow</title>
            <style>body{font-family:sans-serif;padding:24px;} table{width:100%;border-collapse:collapse;} th,td{border:1px solid #ccc;padding:8px;text-align:left;} th{background:#eee;}</style></head>
            <body onload='window.print()'><h2>Reporte Ejecutivo de Inventario y Predicción Logística</h2>
            <p>Generado por StockFlow Desktop</p><br><table><tr><th>SKU</th><th>Producto</th><th>Stock Disp.</th><th>Merma</th><th>t_crit</th><th>Holgura H</th><th>Estado</th></tr>"""
            for p in db.get("products", []):
                ev = evaluate_differential_model(
                    I_0=float(p.get("stock_available", 0)),
                    S_safety=float(p.get("safety_stock", 0)),
                    L=float(p.get("lead_time_days", 0)),
                    a=float(p.get("daily_regular_sales", 0)),
                    mu=float(p.get("merma_rate", 0.0))
                )
                color = "red" if ev['status'] == 'ORDENAR YA' else "green"
                report += f"<tr><td>{p.get('sku')}</td><td>{p.get('name')}</td><td>{p.get('stock_available')}</td><td>{p.get('stock_defective')}</td><td>{ev['t_crit']} d</td><td>{ev['H']} d</td><td style='color:{color};font-weight:bold;'>{ev['status']}</td></tr>"
            report += "</table></body></html>"
            self.wfile.write(report.encode("utf-8"))
            return

        self.send_response(404)
        self.end_headers()

    def do_POST(self):
        url = urlparse(self.path)
        content_len = int(self.headers.get("Content-Length", 0))
        body = self.rfile.read(content_len).decode("utf-8")
        db = load_db()

        if url.path == "/api/products":
            payload = json.loads(body)
            products = db.get("products", [])
            # Reemplazar si existe o agregar
            existing_idx = next((i for i, p in enumerate(products) if p.get("sku") == payload.get("sku")), -1)
            if existing_idx >= 0:
                products[existing_idx] = payload
            else:
                products.append(payload)
            db["products"] = products
            save_db(db)
            self.send_response(200)
            self.end_headers()
            return

        if url.path == "/api/orders":
            payload = json.loads(body)
            orders = db.get("orders", [])
            payload["id"] = max([o.get("id", 0) for o in orders] + [0]) + 1
            orders.insert(0, payload)
            db["orders"] = orders

            # Descontar stock disponible si existe producto
            sku = payload.get("product_sku")
            qty = payload.get("quantity", 1)
            for p in db.get("products", []):
                if p.get("sku") == sku:
                    p["stock_available"] = max(0, p.get("stock_available", 0) - qty)
                    break

            save_db(db)
            self.send_response(200)
            self.end_headers()
            return

        self.send_response(404)
        self.end_headers()

    def do_DELETE(self):
        url = urlparse(self.path)
        db = load_db()

        if url.path.startswith("/api/products/"):
            sku = url.path.split("/")[-1]
            db["products"] = [p for p in db.get("products", []) if p.get("sku") != sku]
            save_db(db)
            self.send_response(200)
            self.end_headers()
            return

        if url.path.startswith("/api/orders/"):
            order_id = int(url.path.split("/")[-1])
            db["orders"] = [o for o in db.get("orders", []) if o.get("id") != order_id]
            save_db(db)
            self.send_response(200)
            self.end_headers()
            return

        self.send_response(404)
        self.end_headers()


def start_server(port: int = 5820):
    HTTPServer.allow_reuse_address = False  # en Windows, True permitiría dos instancias en el mismo puerto
    server = HTTPServer(("127.0.0.1", port), DesktopRequestHandler)
    print(f"[*] Servidor StockFlow Desktop iniciado en: http://127.0.0.1:{port}")
    return server


def open_app(url: str) -> None:
    """Abre la interfaz en una ventana tipo app (Edge/Chrome --app) o en el navegador por defecto."""
    import shutil, subprocess
    candidates = [
        os.path.expandvars(r"%ProgramFiles(x86)%\Microsoft\Edge\Application\msedge.exe"),
        os.path.expandvars(r"%ProgramFiles%\Microsoft\Edge\Application\msedge.exe"),
        os.path.expandvars(r"%ProgramFiles%\Google\Chrome\Application\chrome.exe"),
        os.path.expandvars(r"%LocalAppData%\Google\Chrome\Application\chrome.exe"),
        shutil.which("msedge") or "", shutil.which("chrome") or "",
    ]
    for exe in candidates:
        if exe and os.path.isfile(exe):
            try:
                subprocess.Popen([exe, f"--app={url}", "--window-size=1300,850"])
                return
            except Exception:
                pass
    try:
        webbrowser.open(url)
    except Exception:
        pass


def control_window(url: str, httpd) -> None:
    """Pequeña ventana para reabrir la app o cerrarla (apaga el servidor)."""
    try:
        import tkinter as tk
    except Exception:
        threading.Event().wait()  # sin tkinter: mantener vivo el servidor
        return
    root = tk.Tk()
    root.title("StockFlow")
    root.geometry("340x170")
    root.resizable(False, False)
    tk.Label(root, text="StockFlow está en ejecución", font=("Segoe UI", 12, "bold")).pack(pady=(16, 2))
    tk.Label(root, text=url, fg="#555", font=("Segoe UI", 9)).pack()
    tk.Label(root, text=f"Datos: {DB_FILE}", fg="#888", font=("Segoe UI", 7), wraplength=320).pack(pady=(2, 8))
    row = tk.Frame(root)
    row.pack()
    tk.Button(row, text="Abrir StockFlow", width=15, command=lambda: open_app(url)).pack(side="left", padx=6)

    def salir():
        threading.Thread(target=httpd.shutdown, daemon=True).start()
        root.destroy()

    tk.Button(row, text="Cerrar app", width=15, command=salir).pack(side="left", padx=6)
    root.protocol("WM_DELETE_WINDOW", salir)
    root.mainloop()


def main():
    port = 5820
    url = f"http://127.0.0.1:{port}"
    try:
        httpd = start_server(port)
    except OSError:
        # Ya hay una instancia corriendo: solo abrimos la interfaz.
        open_app(url)
        return
    server_thread = threading.Thread(target=httpd.serve_forever, daemon=True)
    server_thread.start()
    open_app(url)
    control_window(url, httpd)


if __name__ == "__main__":
    main()
