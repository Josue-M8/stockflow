package com.example.domain.analytics

import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Parámetros del modelo matemático de predicción y control de stock:
 * - initialStock (I_0): Stock inicial disponible para venta
 * - safetyStock (S_safety): Reserva de Emergencia
 * - leadTimeDays (L): Tiempo de Importación en días
 * - baseSalesRate (a / v_base): Venta Diaria Regular
 * - peakSalesAmplitude (A): Ventas en Días Pico
 * - cyclePeriodDays (T): Frecuencia de Picos (Días)
 * - defectRateMu (mu): Factor de Merma / deterioro diario
 */
data class PredictionParameters(
    val initialStock: Double,           // I_0
    val safetyStock: Double,           // Reserva de Emergencia (S_safety)
    val leadTimeDays: Double,          // Tiempo de Importación (L)
    val baseSalesRate: Double,         // Venta Diaria Regular (a / v_base)
    val peakSalesAmplitude: Double = 0.0, // Ventas en Días Pico (A)
    val cyclePeriodDays: Double = 7.0, // Frecuencia de Picos (Días)
    val defectRateMu: Double = 0.0     // mu (factor de merma)
)

data class DailySimulationPoint(
    val day: Double,                   // t
    val demandRate: Double,            // V(t)
    val stockLevel: Double,            // I(t)
    val stockBasic: Double,            // I_basic(t)
    val accumulatedSales: Double,      // Ventas(t)
    val accumulatedShrinkage: Double   // Mermas(t)
)

enum class AlertStatus {
    OPTIMAL,       // H >= 0: Normal
    WARNING,       // 0 <= H <= 3: Advertencia preventiva
    CRITICAL       // H < 0: ORDENAR YA (Quiebre inminente)
}

data class PredictionResult(
    val parameters: PredictionParameters,
    val omega: Double,                 // omega = 2*PI / T
    val criticalTimeDays: Double,      // t_crit donde I(t_crit) = S_safety
    val operationalMarginH: Double,    // H = t_crit - L
    val alertStatus: AlertStatus,
    val alertTitle: String,            // "ORDENAR YA" o "Normal"
    val alertMessage: String,
    val totalSalesProjected: Double,
    val totalShrinkageProjected: Double,
    val simulationPoints: List<DailySimulationPoint>
)

object StockPredictionEngine {

    /**
     * Frecuencia angular del ciclo: omega = 2 * PI / T
     */
    fun calculateOmega(periodDays: Double): Double {
        val t = if (periodDays <= 0.0) 7.0 else periodDays
        return 2.0 * PI / t
    }

    /**
     * Demanda: V(t) = v_base + A * sen^2(omega * t)
     */
    fun demandFunction(t: Double, vBase: Double, amplitude: Double, omega: Double): Double {
        if (amplitude <= 0.000001) return vBase
        val s = sin(omega * t)
        return max(0.0, vBase + amplitude * (s * s))
    }

    /**
     * Ventas acumuladas analíticas exactas:
     * Ventas(t) = v_base * t + A * [ t/2 - sen(2*omega*t)/(4*omega) ]
     */
    fun accumulatedSalesExact(t: Double, vBase: Double, amplitude: Double, omega: Double): Double {
        if (t <= 0.0) return 0.0
        if (amplitude <= 0.000001) return vBase * t
        val sinTerm = if (omega > 0.0) sin(2.0 * omega * t) / (4.0 * omega) else 0.0
        val cyclicTerm = amplitude * (t / 2.0 - sinTerm)
        return max(0.0, vBase * t + cyclicTerm)
    }

    /**
     * Solución analítica exacta sin mermas (mu = 0):
     * dI/dt = -V(t)
     */
    fun stockExactNoShrinkage(t: Double, params: PredictionParameters, omega: Double): Double {
        val sales = accumulatedSalesExact(t, params.baseSalesRate, params.peakSalesAmplitude, omega)
        return max(0.0, params.initialStock - sales)
    }

    /**
     * Solución con factor integrante para mermas (mu > 0):
     * dI/dt = -V(t) - mu * I(t)
     */
    fun stockWithShrinkage(t: Double, params: PredictionParameters, omega: Double): Double {
        if (t <= 0.0) return params.initialStock
        val mu = params.defectRateMu
        if (mu <= 0.0000001) {
            return stockExactNoShrinkage(t, params, omega)
        }

        // Si no hay componente cíclico (A == 0), fórmula analítica exacta:
        // I(t) = (I_0 + a/mu) * e^(-mu*t) - (a/mu)
        if (params.peakSalesAmplitude <= 0.000001) {
            val scale = params.baseSalesRate / mu
            val coeff = params.initialStock + scale
            return max(0.0, coeff * exp(-mu * t) - scale)
        }

        // Caso general con picos cíclicos: regla compuesta de Simpson con factor integrante e^(mu*tau)
        val steps = 80
        val h = t / steps
        var integral = 0.0
        for (i in 0..steps) {
            val tau = i * h
            val f = exp(mu * tau) * demandFunction(tau, params.baseSalesRate, params.peakSalesAmplitude, omega)
            val weight = when {
                i == 0 || i == steps -> 1.0
                i % 2 == 1 -> 4.0
                else -> 2.0
            }
            integral += weight * f
        }
        integral *= (h / 3.0)

        val inside = params.initialStock - integral
        val stock = exp(-mu * t) * inside
        return max(0.0, stock)
    }

    /**
     * Resuelve el punto crítico:
     * I(t_crit) - S_safety = 0
     */
    fun findCriticalTime(params: PredictionParameters, omega: Double, maxHorizonDays: Double = 180.0): Double {
        val sSafety = params.safetyStock
        if (params.initialStock <= sSafety) return 0.0

        val mu = params.defectRateMu
        val a = params.baseSalesRate

        // 1. Solución analítica exacta para demanda constante (A == 0)
        if (params.peakSalesAmplitude <= 0.000001) {
            if (mu <= 0.0000001) {
                // I(t) = I_0 - a*t => t_crit = (I_0 - S_safety) / a
                return if (a > 0) (params.initialStock - sSafety) / a else maxHorizonDays
            } else {
                // I(t) = (I_0 + a/mu)*e^(-mu*t) - (a/mu) = S_safety
                // e^(-mu*t) = (S_safety + a/mu) / (I_0 + a/mu)
                val scale = a / mu
                val coeff = params.initialStock + scale
                val target = sSafety + scale
                if (target > 0 && coeff > 0 && target < coeff) {
                    return -ln(target / coeff) / mu
                }
            }
        }

        // 2. Método de bisección de alta precisión para casos cíclicos generales
        var low = 0.0
        var high = maxHorizonDays

        val valAtHigh = stockWithShrinkage(high, params, omega)
        if (valAtHigh > sSafety) {
            return high
        }

        for (iter in 0..60) {
            val mid = (low + high) / 2.0
            val stockAtMid = stockWithShrinkage(mid, params, omega)
            if (stockAtMid > sSafety) {
                low = mid
            } else {
                high = mid
            }
            if ((high - low) < 0.0001) break
        }

        return (low + high) / 2.0
    }

    /**
     * Ejecuta la simulación completa y evalúa el motor de decisión:
     * H = t_crit - L
     * - H < 0: ORDENAR YA (Alerta crítica)
     * - H >= 0: Normal
     */
    fun simulate(params: PredictionParameters, horizonDays: Int = 35): PredictionResult {
        val omega = calculateOmega(params.cyclePeriodDays)
        val tCrit = findCriticalTime(params, omega, maxHorizonDays = max(horizonDays.toDouble(), params.leadTimeDays * 3))
        val hMargin = tCrit - params.leadTimeDays

        val (status, title, message) = when {
            hMargin < 0.0 -> {
                Triple(
                    AlertStatus.CRITICAL,
                    "ORDENAR YA",
                    "¡ORDENAR YA! Holgura H = ${String.format(Locale.US, "%.2f", hMargin)} días. El Tiempo de Importación (${params.leadTimeDays.toInt()}d) supera el tiempo a la Reserva de Emergencia (${String.format(Locale.US, "%.2f", tCrit)}d). ¡Realizar pedido de importación urgente!"
                )
            }
            hMargin <= 3.0 -> {
                Triple(
                    AlertStatus.WARNING,
                    "Normal",
                    "Estado Normal (Atención: Holgura H = +${String.format(Locale.US, "%.2f", hMargin)} días. Se sugiere preparar orden de compra en los próximos días)."
                )
            }
            else -> {
                Triple(
                    AlertStatus.OPTIMAL,
                    "Normal",
                    "Estado Normal: Holgura H = +${String.format(Locale.US, "%.2f", hMargin)} días. Stock seguro con suficiente margen antes de reordenar."
                )
            }
        }

        // Puntos de la curva diaria
        val points = mutableListOf<DailySimulationPoint>()
        val dt = 0.5
        val totalSteps = (horizonDays / dt).toInt()

        for (i in 0..totalSteps) {
            val day = i * dt
            val demand = demandFunction(day, params.baseSalesRate, params.peakSalesAmplitude, omega)
            val stockFull = stockWithShrinkage(day, params, omega)
            val stockBasic = stockExactNoShrinkage(day, params, omega)
            val accSales = accumulatedSalesExact(day, params.baseSalesRate, params.peakSalesAmplitude, omega)
            val accShrink = if (params.defectRateMu > 0.0) {
                max(0.0, params.initialStock - stockFull - accSales)
            } else 0.0

            points.add(
                DailySimulationPoint(
                    day = day,
                    demandRate = demand,
                    stockLevel = stockFull,
                    stockBasic = stockBasic,
                    accumulatedSales = accSales,
                    accumulatedShrinkage = accShrink
                )
            )
        }

        val totalSales = accumulatedSalesExact(horizonDays.toDouble(), params.baseSalesRate, params.peakSalesAmplitude, omega)
        val totalShrink = if (points.isNotEmpty()) points.last().accumulatedShrinkage else 0.0

        return PredictionResult(
            parameters = params,
            omega = omega,
            criticalTimeDays = tCrit,
            operationalMarginH = hMargin,
            alertStatus = status,
            alertTitle = title,
            alertMessage = message,
            totalSalesProjected = totalSales,
            totalShrinkageProjected = totalShrink,
            simulationPoints = points
        )
    }

    /**
     * Calcula la rotación de todos los productos resolviendo la integral definida:
     * Ventas(T) = integral_0^T V(t) dt
     * en el periodo solicitado (ej. T = 30 días).
     * Retorna la lista ordenada de mayor a menor rotación.
     */
    fun calculateTurnoverRanking(products: List<com.example.data.model.Product>, horizonDays: Double = 30.0): List<ProductTurnoverItem> {
        if (products.isEmpty()) return emptyList()

        val items = products.map { product ->
            val omega = calculateOmega(product.cycleDays)
            val integralSales = accumulatedSalesExact(horizonDays, product.baseSalesRate, product.peakSalesAmplitude, omega)
            product to integralSales
        }.sortedByDescending { it.second }

        val total = items.size
        return items.mapIndexed { index, (product, integralVal) ->
            val category = when {
                index == 0 -> "Alta Rotación (Top)"
                index == total - 1 && total > 1 -> "Bajo Rendimiento (Estancado)"
                else -> "Rotación Moderada"
            }
            ProductTurnoverItem(
                product = product,
                accumulatedSalesIntegral = integralVal,
                dailyRate = product.baseSalesRate,
                turnoverCategory = category,
                rank = index + 1
            )
        }
    }
}

data class ProductTurnoverItem(
    val product: com.example.data.model.Product,
    val accumulatedSalesIntegral: Double,
    val dailyRate: Double,
    val turnoverCategory: String,
    val rank: Int
)

