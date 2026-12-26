"""
StockFlow - Backend Analítico de Predicción Logística
Resuelve la ecuación diferencial de inventario:
    dI/dt = -(a + b*t) - mu * I(t)
con condición inicial I(0) = I_0.

Calcula el tiempo crítico t_crit donde I(t_crit) = S_safety
y la holgura operativa H = t_crit - L.
"""

import math
from dataclasses import dataclass
from typing import Dict, Any, List, Optional


@dataclass
class CaseParameters:
    model_name: str
    I_0: float         # Stock inicial
    S_safety: float    # Reserva de Emergencia
    L: float           # Tiempo de Importación en días
    a: float           # Venta Diaria Regular
    b: float = 0.0     # Tendencia de variación
    mu: float = 0.0    # Tasa de merma/deterioro diario


@dataclass
class PredictionEvaluation:
    model_name: str
    t_crit: float
    H: float
    status: str
    analytical_formula: str
    rk4_t_crit: float


def rk4_step(t: float, I: float, h: float, a: float, b: float, mu: float) -> float:
    """Un paso del método de Runge-Kutta de 4to orden (RK4)."""
    def f(curr_t: float, curr_I: float) -> float:
        demand = a + b * curr_t
        return -demand - mu * curr_I

    k1 = f(t, I)
    k2 = f(t + 0.5 * h, I + 0.5 * h * k1)
    k3 = f(t + 0.5 * h, I + 0.5 * h * k2)
    k4 = f(t + h, I + h * k3)

    return I + (h / 6.0) * (k1 + 2.0 * k2 + 2.0 * k3 + k4)


def solve_rk4_trajectory(
    I_0: float,
    a: float,
    b: float,
    mu: float,
    t_max: float = 40.0,
    dt: float = 0.005
) -> List[tuple[float, float]]:
    """Genera la trayectoria I(t) usando RK4."""
    points = [(0.0, I_0)]
    current_I = I_0
    current_t = 0.0
    steps = int(t_max / dt)

    for _ in range(steps):
        current_I = rk4_step(current_t, current_I, dt, a, b, mu)
        current_t += dt
        points.append((current_t, current_I))
        if current_I <= 0.0:
            break

    return points


def solve_rk4_t_crit(
    I_0: float,
    S_safety: float,
    a: float,
    b: float,
    mu: float,
    t_max: float = 60.0,
    dt: float = 0.001
) -> float:
    """Encuentra t_crit donde I(t_crit) = S_safety usando RK4."""
    current_I = I_0
    current_t = 0.0
    steps = int(t_max / dt)

    for _ in range(steps):
        next_I = rk4_step(current_t, current_I, dt, a, b, mu)
        if next_I <= S_safety:
            # Interpolación lineal en el sub-paso
            fraction = (current_I - S_safety) / (current_I - next_I) if current_I != next_I else 0.0
            return current_t + fraction * dt
        current_I = next_I
        current_t += dt

    return t_max


def evaluate_analytical(params: CaseParameters) -> PredictionEvaluation:
    """
    Evalúa la ecuación diferencial de forma analítica exacta
    y la compara con el método numérico Runge-Kutta 4.
    """
    I_0 = params.I_0
    S_safe = params.S_safety
    L = params.L
    a = params.a
    mu = params.mu

    if mu <= 1e-9:
        # Variación lineal sin mermas: I(t) = I_0 - a*t
        t_crit = (I_0 - S_safe) / a
        formula_str = f"I(t) = {I_0} - {a}*t"
    else:
        # Factor integrante: e^(mu*t) => I(t) = (I_0 + a/mu)*e^(-mu*t) - (a/mu)
        scale = a / mu
        coeff = I_0 + scale
        # Para I(t_crit) = S_safe => (I_0 + scale)*e^(-mu*t) - scale = S_safe
        # e^(-mu*t) = (S_safe + scale) / (I_0 + scale)
        ratio = (S_safe + scale) / coeff
        t_crit = -math.log(ratio) / mu
        formula_str = f"I(t) = {coeff:.0f}*e^(-{mu}t) - {scale:.0f}"

    H = t_crit - L

    # Estado según requerimiento estricto del usuario
    if H < 0.0:
        status = "ORDENAR YA"
    else:
        status = "Normal"

    # Verificación con RK4
    rk4_t = solve_rk4_t_crit(I_0, S_safe, a, params.b, mu)

    return PredictionEvaluation(
        model_name=params.model_name,
        t_crit=round(t_crit, 2),
        H=round(H, 2),
        status=status,
        analytical_formula=formula_str,
        rk4_t_crit=round(rk4_t, 2)
    )


# Tres Casos Estándar Requeridos
STANDARD_CASES = [
    CaseParameters(
        model_name="Lentes Modelo 2387T",
        I_0=40.0,
        S_safety=10.0,
        L=5.0,
        a=1.2,
        b=0.0,
        mu=0.0
    ),
    CaseParameters(
        model_name="Lentes Modelo 81760",
        I_0=35.0,
        S_safety=5.0,
        L=10.0,
        a=2.0,
        b=0.0,
        mu=0.01
    ),
    CaseParameters(
        model_name="Lentes Modelo 1208",
        I_0=30.0,
        S_safety=5.0,
        L=15.0,
        a=2.5,
        b=0.0,
        mu=0.0
    ),
]


def get_standard_cases_evaluation() -> List[Dict[str, Any]]:
    """Evalúa los tres casos de prueba obligatorios."""
    evaluations = []
    for case in STANDARD_CASES:
        res = evaluate_analytical(case)
        evaluations.append({
            "model_name": res.model_name,
            "I_0": case.I_0,
            "S_safety": case.S_safety,
            "L": case.L,
            "a": case.a,
            "mu": case.mu,
            "t_crit": f"{res.t_crit:.2f}",
            "H": f"{res.H:+.2f}",
            "status": res.status,
            "formula": res.analytical_formula,
            "rk4_t_crit": f"{res.rk4_t_crit:.2f}"
        })
    return evaluations


def calculate_sales_integral(a: float, b: float = 0.0, A: float = 0.0, T_cycle: float = 7.0, horizon_T: float = 30.0) -> float:
    """
    Calcula la integral definida de ventas acumuladas:
        Ventas(T) = integral_0^T V(t) dt
    donde V(t) = (a + b*t) + A * sen^2(omega * t), con omega = 2*pi / T_cycle.
    """
    if horizon_T <= 0.0:
        return 0.0

    # Término regular: integral_0^T (a + b*t) dt = a*T + 0.5*b*T^2
    regular_integral = a * horizon_T + 0.5 * b * (horizon_T ** 2)

    # Término cíclico: integral_0^T A*sen^2(omega*t) dt = A * [ T/2 - sen(2*omega*T)/(4*omega) ]
    if A > 1e-6 and T_cycle > 1e-6:
        omega = 2.0 * math.pi / T_cycle
        cyclic_integral = A * (horizon_T / 2.0 - math.sin(2.0 * omega * horizon_T) / (4.0 * omega))
    else:
        cyclic_integral = 0.0

    return round(regular_integral + cyclic_integral, 2)


def get_turnover_ranking(T: float = 30.0) -> List[Dict[str, Any]]:
    """
    Determina el volumen total de cada producto aplicando cálculo integral
    evaluado en el periodo T (ej. T = 30 días).
    Retorna un JSON ordenado de mayor a menor rotación.
    """
    ranking_data = []

    for case in STANDARD_CASES:
        total_vol = calculate_sales_integral(
            a=case.a,
            b=case.b,
            A=0.0,
            T_cycle=7.0,
            horizon_T=T
        )
        ranking_data.append({
            "model_name": case.model_name,
            "daily_sales_rate": case.a,
            "period_days": T,
            "accumulated_sales_integral": total_vol
        })

    # Ordenar de mayor a menor rotación
    ranking_data.sort(key=lambda x: x["accumulated_sales_integral"], reverse=True)

    # Asignar clasificación de rotación y color
    total_items = len(ranking_data)
    for idx, item in enumerate(ranking_data):
        if idx == 0:
            item["category"] = "Alta Rotación (Top)"
            item["color_tag"] = "Menta"
            item["color_hex"] = "#26A69A"
        elif idx == total_items - 1:
            item["category"] = "Baja Rotación (Estancado)"
            item["color_tag"] = "Anaranjado"
            item["color_hex"] = "#FF7043"
        else:
            item["category"] = "Rotación Media"
            item["color_tag"] = "Amarillo Yema"
            item["color_hex"] = "#F9B828"

    return ranking_data


if __name__ == "__main__":
    import json
    results = get_standard_cases_evaluation()
    print("=== RESULTADOS DEL BACKEND ANALÍTICO (RK4 / ANALÍTICO) ===")
    print(json.dumps(results, indent=2, ensure_ascii=False))

    print("\n=== RANKING DE ROTACIÓN (INTEGRAL DEFINIDA T=30 DÍAS) ===")
    ranking = get_turnover_ranking(T=30.0)
    print(json.dumps(ranking, indent=2, ensure_ascii=False))

