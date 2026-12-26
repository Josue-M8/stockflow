import os
import sys
import unittest
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from analytics_service import evaluate_analytical, STANDARD_CASES, solve_rk4_t_crit


class TestAnalyticsEngine(unittest.TestCase):

    def test_case_1_stable_sin_mermas(self):
        """
        Caso 1 (Estable sin mermas): Lentes Modelo 2387T
        Parámetros: I_0 = 40, S_safety = 10, L = 5 días, a = 1.2, b = 0, mu = 0.
        Resultado esperado: t_crit = 25.00 días. Holgura H = +20.00 días. Estado: Normal.
        """
        case1 = STANDARD_CASES[0]
        res = evaluate_analytical(case1)
        self.assertEqual(res.model_name, "Lentes Modelo 2387T")
        self.assertAlmostEqual(res.t_crit, 25.00, places=2)
        self.assertAlmostEqual(res.H, 20.00, places=2)
        self.assertEqual(res.status, "Normal")
        # Verificar coincidencia con Runge-Kutta
        self.assertAlmostEqual(res.rk4_t_crit, 25.00, places=1)

    def test_case_2_con_factor_de_merma(self):
        """
        Caso 2 (Con factor de merma): Lentes Modelo 81760
        Parámetros: I_0 = 35, S_safety = 5, L = 10 días, a = 2.0, b = 0, mu = 0.01.
        Matemática a evaluar: Integral con factor integrante I(t) = 235*e^(-0.01t) - 200.
        Resultado esperado: t_crit ≈ 13.66 días. Holgura H = +3.66 días. Estado: Normal.
        """
        case2 = STANDARD_CASES[1]
        res = evaluate_analytical(case2)
        self.assertEqual(res.model_name, "Lentes Modelo 81760")
        self.assertAlmostEqual(res.t_crit, 13.66, places=2)
        self.assertAlmostEqual(res.H, 3.66, places=2)
        self.assertEqual(res.status, "Normal")
        self.assertIn("235", res.analytical_formula)
        self.assertIn("200", res.analytical_formula)
        # Verificar coincidencia con Runge-Kutta 4
        self.assertAlmostEqual(res.rk4_t_crit, 13.66, places=1)

    def test_case_3_quiebre_inminente(self):
        """
        Caso 3 (Quiebre inminente de stock): Lentes Modelo 1208
        Parámetros: I_0 = 30, S_safety = 5, L = 15 días, a = 2.5, b = 0, mu = 0.
        Resultado esperado: t_crit = 10.00 días. Holgura H = -5.00 días.
        Comportamiento esperado: Alerta crítica 'ORDENAR YA'.
        """
        case3 = STANDARD_CASES[2]
        res = evaluate_analytical(case3)
        self.assertEqual(res.model_name, "Lentes Modelo 1208")
        self.assertAlmostEqual(res.t_crit, 10.00, places=2)
        self.assertAlmostEqual(res.H, -5.00, places=2)
        self.assertEqual(res.status, "ORDENAR YA")
        # Verificar coincidencia con Runge-Kutta 4
        self.assertAlmostEqual(res.rk4_t_crit, 10.00, places=1)


    def test_turnover_definite_integral_ranking(self):
        """
        Prueba la determinación de rotación de productos mediante cálculo integral:
        Ventas(T) = integral_0^T V(t) dt con T = 30 días.
        - Lentes Modelo 1208: a = 2.5 => Ventas(30) = 2.5 * 30 = 75.0 u (Top / Mayor Rotación)
        - Lentes Modelo 81760: a = 2.0 => Ventas(30) = 2.0 * 30 = 60.0 u (Rotación Media)
        - Lentes Modelo 2387T: a = 1.2 => Ventas(30) = 1.2 * 30 = 36.0 u (Menor Rotación / Estancado)
        """
        from analytics_service import get_turnover_ranking, calculate_sales_integral

        # Comprobar integrales individuales
        self.assertAlmostEqual(calculate_sales_integral(a=2.5, horizon_T=30.0), 75.0, places=2)
        self.assertAlmostEqual(calculate_sales_integral(a=2.0, horizon_T=30.0), 60.0, places=2)
        self.assertAlmostEqual(calculate_sales_integral(a=1.2, horizon_T=30.0), 36.0, places=2)

        ranking = get_turnover_ranking(T=30.0)
        self.assertEqual(len(ranking), 3)

        # Ordenado estrictamente de mayor a menor rotación
        self.assertEqual(ranking[0]["model_name"], "Lentes Modelo 1208")
        self.assertEqual(ranking[0]["accumulated_sales_integral"], 75.0)
        self.assertEqual(ranking[0]["color_tag"], "Menta")

        self.assertEqual(ranking[1]["model_name"], "Lentes Modelo 81760")
        self.assertEqual(ranking[1]["accumulated_sales_integral"], 60.0)

        self.assertEqual(ranking[2]["model_name"], "Lentes Modelo 2387T")
        self.assertEqual(ranking[2]["accumulated_sales_integral"], 36.0)
        self.assertEqual(ranking[2]["color_tag"], "Anaranjado")


if __name__ == "__main__":
    unittest.main()
